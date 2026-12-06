package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mood350.panoptes.platform.support.CrossTenantProbe;
import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Isolation entre établissements sur PostgreSQL réel, avec le compte applicatif (ADR-003).
 * T1 lecture croisée, T2 écriture croisée, T3 mise à jour et suppression croisées,
 * T4 référence croisée, T5 contexte absent.
 */
@SpringBootTest
class TenantIsolationIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    DatabaseContext db;

    @Autowired
    JdbcTemplate appJdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    final JdbcTemplate admin = PostgresTestDatabase.admin();
    TenantFixtures f;

    @BeforeEach
    void fixtures() {
        f = TenantFixtures.create(admin);
    }

    @Test
    void t1_crossTenantReadsSeeNothing() {
        Map<String, Integer> fromA = CrossTenantProbe.leaks(db, f.tenantA, f.tenantB);
        Map<String, Integer> fromB = CrossTenantProbe.leaks(db, f.tenantB, f.tenantA);
        assertThat(fromA).allSatisfy((query, n) -> assertThat(n).as(query).isZero());
        assertThat(fromB).allSatisfy((query, n) -> assertThat(n).as(query).isZero());
        // Contrôle positif : les données de l'établissement courant restent visibles.
        assertThat(count(f.tenantA, "SELECT count(*) FROM panoptes.tenant_membership")).isEqualTo(2);
        assertThat(count(f.tenantA, "SELECT count(*) FROM panoptes.integration")).isEqualTo(1);
        assertThat(count(f.tenantA, "SELECT count(*) FROM panoptes.tenant")).isEqualTo(1);
        assertThat(count(f.tenantA, "SELECT count(*) FROM panoptes.user_account")).isEqualTo(2);
    }

    @Test
    void t2_crossTenantWritesAreRejectedByRls() {
        assertRlsViolation(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.tenant_membership (tenant_id, user_id, status) VALUES (?, ?, 'ACTIVE')",
                f.tenantB, f.userA)));
        assertRlsViolation(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.integration (tenant_id, id, issuer, client_id, status) "
                        + "VALUES (?, ?, 'iss', ?, 'ACTIVE')", f.tenantB, UUID.randomUUID(), "x-" + UUID.randomUUID())));
        assertRlsViolation(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.tenant (id, slug, display_name, status) VALUES (?, ?, 'X', 'ACTIVE')",
                UUID.randomUUID(), "fictif-" + UUID.randomUUID().toString().substring(0, 8))));
        // Déplacer une ligne de A vers B par mise à jour est aussi refusé (WITH CHECK).
        assertRlsViolation(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "UPDATE panoptes.integration SET tenant_id = ? WHERE id = ?", f.tenantB, f.integrationA)));
    }

    @Test
    void t3_crossTenantUpdatesAndDeletesAffectNothing() {
        int updated = db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "UPDATE panoptes.integration SET status = 'REVOKED' WHERE tenant_id = ?", f.tenantB)
                + jdbc.update("UPDATE panoptes.tenant SET display_name = 'Piraté' WHERE id = ?", f.tenantB)
                + jdbc.update("UPDATE panoptes.tenant_membership SET status = 'SUSPENDED' WHERE tenant_id = ?",
                        f.tenantB));
        int deleted = db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "DELETE FROM panoptes.membership_role WHERE tenant_id = ?", f.tenantB));
        assertThat(updated).isZero();
        assertThat(deleted).isZero();
        // Vérification hors RLS : B est intact.
        assertThat(admin.queryForObject("SELECT status FROM panoptes.integration WHERE id = ?", String.class,
                f.integrationB)).isEqualTo("ACTIVE");
        assertThat(admin.queryForObject("SELECT display_name FROM panoptes.tenant WHERE id = ?", String.class,
                f.tenantB)).isEqualTo("Microfinance Fictive B");
        assertThat(admin.queryForObject("SELECT count(*) FROM panoptes.membership_role WHERE tenant_id = ?",
                Integer.class, f.tenantB)).isEqualTo(2);
    }

    @Test
    void t4_crossTenantReferencesAreImpossible() {
        // userB n'est membre que de B : un rôle dans A le concernant viole la clé étrangère composite.
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'TENANT_ADMIN')",
                f.tenantA, f.userB)))
                .isInstanceOf(DataAccessException.class)
                .satisfies(e -> assertThat(sqlState(e)).isEqualTo("23503"));
        // Viser directement l'appartenance de B : refusé par la RLS.
        assertRlsViolation(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'TENANT_ADMIN')",
                f.tenantB, f.userB)));
        // Un rôle de plateforme ne peut pas être attribué dans un établissement (FK composite sur la portée).
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(
                "INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'PLATFORM_ADMIN')",
                f.tenantA, f.userA)))
                .isInstanceOf(DataAccessException.class)
                .satisfies(e -> assertThat(sqlState(e)).isEqualTo("23503"));
    }

    @Test
    void t5_withoutContextNothingIsVisibleOrWritable() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Integer visible = tx.execute(s -> appJdbc.queryForObject(
                "SELECT (SELECT count(*) FROM panoptes.tenant) + (SELECT count(*) FROM panoptes.tenant_membership)"
                        + " + (SELECT count(*) FROM panoptes.membership_role) + (SELECT count(*) FROM panoptes.integration)"
                        + " + (SELECT count(*) FROM panoptes.user_account)"
                        + " + (SELECT count(*) FROM panoptes.platform_role_assignment)", Integer.class));
        assertThat(visible).isZero();
        assertRlsViolation(() -> tx.execute(s -> appJdbc.update(
                "INSERT INTO panoptes.tenant_membership (tenant_id, user_id, status) VALUES (?, ?, 'ACTIVE')",
                f.tenantA, f.userB)));
        // Le catalogue (sans donnée d'établissement) reste lisible.
        assertThat(appJdbc.queryForObject("SELECT count(*) FROM panoptes.role", Integer.class)).isEqualTo(10);
    }

    private int count(UUID tenant, String sql) {
        return db.inTenant(tenant, jdbc -> jdbc.queryForObject(sql, Integer.class));
    }

    static void assertRlsViolation(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(DataAccessException.class)
                .satisfies(e -> assertThat(sqlState(e)).as("violation de politique RLS").isEqualTo("42501"));
    }

    static String sqlState(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }
}
