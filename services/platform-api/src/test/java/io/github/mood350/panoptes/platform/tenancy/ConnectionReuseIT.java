package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * T6 — réutilisation d'une même connexion PostgreSQL : le pool est réduit à <b>une seule</b>
 * connexion, et chaque vérification contrôle qu'il s'agit bien du même processus serveur
 * ({@code pg_backend_pid()}). Aucun contexte ne doit survivre à un COMMIT, un ROLLBACK ou une
 * exception, et un contexte de session laissé par un code fautif doit bloquer la transaction suivante.
 */
@SpringBootTest(properties = "spring.datasource.hikari.maximum-pool-size=1")
class ConnectionReuseIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    DatabaseContext db;

    @Autowired
    JdbcTemplate appJdbc;

    TenantFixtures f;
    int backendPid;

    @BeforeEach
    void setUp() {
        f = TenantFixtures.create(PostgresTestDatabase.admin());
        backendPid = pid();
    }

    @AfterEach
    void resetSession() {
        appJdbc.execute("RESET app.tenant_id");
    }

    @Test
    void contextDoesNotSurviveCommit() {
        int pidInTx = db.inTenant(f.tenantA, jdbc -> {
            assertThat(jdbc.queryForObject("SELECT count(*) FROM panoptes.tenant_membership", Integer.class)).isEqualTo(2);
            return jdbc.queryForObject("SELECT pg_backend_pid()", Integer.class);
        });
        assertThat(pidInTx).isEqualTo(backendPid);
        assertCleanConnection();
    }

    @Test
    void contextDoesNotSurviveRollback() {
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> {
            jdbc.queryForObject("SELECT count(*) FROM panoptes.tenant_membership", Integer.class);
            throw new IllegalStateException("échec simulé après pose du contexte");
        })).hasMessageContaining("échec simulé");
        assertCleanConnection();
    }

    @Test
    void contextDoesNotSurviveSqlError() {
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> jdbc.queryForObject("SELECT 1/0", Integer.class)))
                .hasMessageContaining("division");
        assertCleanConnection();
    }

    @Test
    void resolutionAndPlatformContextsDoNotSurvive() {
        db.resolveUser(TenantFixtures.ISSUER, f.subjectMulti, (jdbc, user) -> user.orElseThrow());
        db.resolveClient(TenantFixtures.ISSUER, f.clientA,
                jdbc -> jdbc.queryForObject("SELECT count(*) FROM panoptes.integration", Integer.class));
        db.inPlatform(jdbc -> jdbc.queryForObject("SELECT count(*) FROM panoptes.audit_event", Integer.class));
        assertCleanConnection();
    }

    @Test
    void nextTenantSeesOnlyItsOwnRowsOnTheSameConnection() {
        db.inTenant(f.tenantA, jdbc -> jdbc.queryForObject("SELECT 1", Integer.class));
        List<Object> tenants = db.inTenant(f.tenantB, jdbc -> {
            assertThat(jdbc.queryForObject("SELECT pg_backend_pid()", Integer.class)).isEqualTo(backendPid);
            return jdbc.queryForList("SELECT DISTINCT tenant_id FROM panoptes.tenant_membership", Object.class);
        });
        assertThat(tenants).containsExactly(f.tenantB);
    }

    @Test
    void sessionLevelContextLeftByFaultyCodeBlocksTheNextTransaction() {
        // Code fautif : SET de session (et non local) hors de DatabaseContext.
        appJdbc.execute("SET app.tenant_id = '" + f.tenantA + "'");
        assertThat(pid()).isEqualTo(backendPid);
        assertThatThrownBy(() -> db.inTenant(f.tenantB, jdbc -> 1)).hasMessageContaining("Contexte résiduel");
        assertThatThrownBy(() -> db.resolveUser(TenantFixtures.ISSUER, f.subjectA, (jdbc, u) -> 1))
                .hasMessageContaining("Contexte résiduel");
    }

    @Test
    void nestedContextsAreRefused() {
        assertThatThrownBy(() -> db.resolveUser(TenantFixtures.ISSUER, f.subjectMulti,
                (jdbc, user) -> db.inTenant(f.tenantA, inner -> 1)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("imbriqué");
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> db.inTenant(f.tenantB, inner -> 1)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("imbriqué");
        assertCleanConnection();
    }

    private int pid() {
        Integer pid = appJdbc.queryForObject("SELECT pg_backend_pid()", Integer.class);
        return pid == null ? -1 : pid;
    }

    /** Même connexion physique, aucune variable de contexte, aucune ligne visible sans contexte. */
    private void assertCleanConnection() {
        assertThat(pid()).as("même connexion serveur").isEqualTo(backendPid);
        for (String setting : DatabaseContext.CONTEXT_SETTINGS) {
            assertThat(appJdbc.queryForObject("SELECT coalesce(current_setting(?, true), '')", String.class, setting))
                    .as(setting).isEmpty();
        }
        assertThat(appJdbc.queryForObject(
                "SELECT (SELECT count(*) FROM panoptes.tenant_membership) + (SELECT count(*) FROM panoptes.integration)"
                        + " + (SELECT count(*) FROM panoptes.tenant) + (SELECT count(*) FROM panoptes.user_account)"
                        + " + (SELECT count(*) FROM panoptes.audit_event)",
                Integer.class)).as("lignes visibles sans contexte").isZero();
    }
}
