package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.mood350.panoptes.platform.support.CrossTenantProbe;
import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

/**
 * T10 — méta-test : les tests d'isolation détectent bien un retrait de la RLS.
 *
 * <p>Chaque cas crée une <b>base jetable</b> (jamais la base partagée des autres tests), y applique
 * les vraies migrations avec le compte de migration, vérifie que la sonde T1 ne voit aucune fuite,
 * puis <b>désactive réellement</b> la protection et vérifie que la même sonde voit la fuite.
 * {@code NO FORCE ROW LEVEL SECURITY} seul ne prouverait rien : il ne concerne que le propriétaire,
 * et le compte applicatif ne l'est pas.
 */
class RlsRemovalDetectionIT {

    final JdbcTemplate admin = PostgresTestDatabase.admin();

    @Test
    void disablingRlsIsDetected() {
        assertLeakDetectedAfter(migrator -> migrator.execute(
                "ALTER TABLE panoptes.tenant_membership DISABLE ROW LEVEL SECURITY"), "tenant_membership");
    }

    @Test
    void permissivePolicyIsDetected() {
        assertLeakDetectedAfter(migrator -> {
            migrator.execute("DROP POLICY integration_isolation ON panoptes.integration");
            migrator.execute("CREATE POLICY integration_open ON panoptes.integration USING (true)");
        }, "integration");
    }

    @Test
    void noForceAloneDoesNotWeakenTheApplicationRole() {
        // Contre-épreuve : NO FORCE ne concerne que le propriétaire ; aucune fuite pour le compte applicatif.
        Map<String, Integer> leaks = withDisposableDatabase(migrator -> migrator.execute(
                "ALTER TABLE panoptes.tenant_membership NO FORCE ROW LEVEL SECURITY"));
        assertThat(CrossTenantProbe.total(leaks)).isZero();
    }

    private void assertLeakDetectedAfter(Consumer<JdbcTemplate> weaken, String table) {
        Map<String, Integer> leaks = withDisposableDatabase(weaken);
        assertThat(CrossTenantProbe.total(leaks)).as("fuite détectée par la sonde T1").isPositive();
        assertThat(leaks).hasEntrySatisfying(table + " (ciblé)", n -> assertThat(n).isPositive());
    }

    /** Crée la base, migre, contrôle l'absence de fuite, affaiblit, renvoie la sonde, supprime la base. */
    private Map<String, Integer> withDisposableDatabase(Consumer<JdbcTemplate> weaken) {
        String name = "t10_" + UUID.randomUUID().toString().replace("-", "");
        admin.execute("CREATE DATABASE " + name);
        try {
            String url = PostgresTestDatabase.jdbcUrl(name);
            JdbcTemplate dbAdmin = new JdbcTemplate(PostgresTestDatabase.dataSource(url,
                    PostgresTestDatabase.ADMIN_USER, PostgresTestDatabase.ADMIN_PASSWORD));
            // Mêmes préalables que infrastructure/database/init pour cette base.
            dbAdmin.execute("REVOKE CREATE ON SCHEMA public FROM PUBLIC");
            dbAdmin.execute("CREATE SCHEMA panoptes AUTHORIZATION " + PostgresTestDatabase.MIGRATOR_USER);
            dbAdmin.execute("GRANT USAGE ON SCHEMA panoptes TO " + PostgresTestDatabase.APP_USER);
            Flyway.configure()
                    .dataSource(url, PostgresTestDatabase.MIGRATOR_USER, PostgresTestDatabase.MIGRATOR_PASSWORD)
                    .schemas("panoptes").defaultSchema("panoptes").createSchemas(false)
                    .placeholders(Map.of("appRole", PostgresTestDatabase.APP_USER))
                    .load().migrate();

            TenantFixtures f = TenantFixtures.create(dbAdmin);
            DataSource app = PostgresTestDatabase.dataSource(url, PostgresTestDatabase.APP_USER,
                    PostgresTestDatabase.APP_PASSWORD);
            DatabaseContext db = new DatabaseContext(new JdbcTemplate(app), new DataSourceTransactionManager(app));
            assertThat(CrossTenantProbe.total(CrossTenantProbe.leaks(db, f.tenantA, f.tenantB)))
                    .as("aucune fuite avant affaiblissement").isZero();

            weaken.accept(new JdbcTemplate(PostgresTestDatabase.dataSource(url,
                    PostgresTestDatabase.MIGRATOR_USER, PostgresTestDatabase.MIGRATOR_PASSWORD)));
            return CrossTenantProbe.leaks(db, f.tenantA, f.tenantB);
        } finally {
            admin.execute("DROP DATABASE " + name + " WITH (FORCE)");
        }
    }
}
