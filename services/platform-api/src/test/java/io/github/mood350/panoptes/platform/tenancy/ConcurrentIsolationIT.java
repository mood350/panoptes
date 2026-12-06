package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * T7 — concurrence : 16 fils se partagent un pool de 2 connexions et alternent les établissements
 * A et B sur 2 000 transactions. Chaque lecture doit ne contenir que les lignes de l'établissement
 * courant, en nombre exact.
 */
@SpringBootTest(properties = "spring.datasource.hikari.maximum-pool-size=2")
class ConcurrentIsolationIT {

    static final int THREADS = 16;
    static final int ITERATIONS = 2_000;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    DatabaseContext db;

    @Test
    void noRowLeaksUnderConcurrency() throws Exception {
        TenantFixtures f = TenantFixtures.create(PostgresTestDatabase.admin());
        AtomicInteger foreignRows = new AtomicInteger();
        AtomicInteger wrongCounts = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            for (int i = 0; i < ITERATIONS; i++) {
                UUID tenant = i % 2 == 0 ? f.tenantA : f.tenantB;
                futures.add(pool.submit(() -> {
                    List<UUID> seen = db.inTenant(tenant, jdbc -> jdbc.queryForList(
                            "SELECT tenant_id FROM panoptes.tenant_membership "
                                    + "UNION ALL SELECT tenant_id FROM panoptes.integration "
                                    + "UNION ALL SELECT id FROM panoptes.tenant", UUID.class));
                    seen.stream().filter(t -> !t.equals(tenant)).forEach(t -> foreignRows.incrementAndGet());
                    // A et B : 2 appartenances + 1 intégration + 1 établissement chacun.
                    if (seen.size() != 4) {
                        wrongCounts.incrementAndGet();
                    }
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        }
        assertThat(foreignRows.get()).as("lignes d'un autre établissement").isZero();
        assertThat(wrongCounts.get()).as("lectures incomplètes ou en trop").isZero();
    }
}
