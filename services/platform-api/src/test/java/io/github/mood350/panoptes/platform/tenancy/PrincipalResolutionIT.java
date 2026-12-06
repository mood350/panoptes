package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import java.util.List;
import java.util.Optional;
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
 * D-09 — résolution du principal avant le contexte tenant (ADR-003) : lecture seule, limitée au
 * principal, et sans effet dès qu'un contexte tenant est posé.
 */
@SpringBootTest
class PrincipalResolutionIT {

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

    TenantFixtures f;

    @BeforeEach
    void fixtures() {
        f = TenantFixtures.create(PostgresTestDatabase.admin());
    }

    @Test
    void userResolutionSeesOnlyTheirOwnMembershipsAndTenants() {
        List<UUID> tenants = db.resolveUser(TenantFixtures.ISSUER, f.subjectMulti, (jdbc, user) -> {
            assertThat(user).contains(f.userMulti);
            assertThat(jdbc.queryForList("SELECT user_id FROM panoptes.tenant_membership", UUID.class))
                    .containsOnly(f.userMulti).hasSize(2);
            assertThat(jdbc.queryForList("SELECT role_code FROM panoptes.membership_role", String.class))
                    .containsExactlyInAnyOrder("AUDITOR", "AML_ANALYST");
            assertThat(jdbc.queryForList("SELECT id FROM panoptes.user_account", UUID.class)).containsExactly(f.userMulti);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM panoptes.integration", Integer.class)).isZero();
            return jdbc.queryForList("SELECT id FROM panoptes.tenant", UUID.class);
        });
        assertThat(tenants).containsExactlyInAnyOrder(f.tenantA, f.tenantB);

        List<UUID> tenantsOfA = db.resolveUser(TenantFixtures.ISSUER, f.subjectA,
                (jdbc, user) -> jdbc.queryForList("SELECT tenant_id FROM panoptes.tenant_membership", UUID.class));
        assertThat(tenantsOfA).containsExactly(f.tenantA);
    }

    @Test
    void unknownUserResolvesToNothing() {
        Integer visible = db.resolveUser(TenantFixtures.ISSUER, "sub-inconnu-" + UUID.randomUUID(), (jdbc, user) -> {
            assertThat(user).isEmpty();
            return jdbc.queryForObject("SELECT (SELECT count(*) FROM panoptes.tenant_membership)"
                    + " + (SELECT count(*) FROM panoptes.tenant) + (SELECT count(*) FROM panoptes.user_account)",
                    Integer.class);
        });
        assertThat(visible).isZero();
        // Même subject chez un autre émetteur : autre identité, rien de visible.
        Optional<UUID> other = db.resolveUser("http://autre-emetteur.example/realms/x", f.subjectA, (jdbc, user) -> user);
        assertThat(other).isEmpty();
    }

    @Test
    void clientResolutionSeesOnlyItsIntegrationAndTenant() {
        db.resolveClient(TenantFixtures.ISSUER, f.clientA, jdbc -> {
            assertThat(jdbc.queryForList("SELECT id FROM panoptes.integration", UUID.class)).containsExactly(f.integrationA);
            assertThat(jdbc.queryForList("SELECT id FROM panoptes.tenant", UUID.class)).containsExactly(f.tenantA);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM panoptes.tenant_membership", Integer.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM panoptes.user_account", Integer.class)).isZero();
            return null;
        });
    }

    @Test
    void resolutionIsReadOnly() {
        assertThatThrownBy(() -> db.resolveUser(TenantFixtures.ISSUER, f.subjectMulti, (jdbc, user) -> jdbc.update(
                "UPDATE panoptes.tenant_membership SET status = 'SUSPENDED' WHERE user_id = ?", f.userMulti)))
                .isInstanceOf(DataAccessException.class)
                .satisfies(e -> assertThat(TenantIsolationIT.sqlState(e)).isEqualTo("25006"));
        assertThatThrownBy(() -> db.resolveClient(TenantFixtures.ISSUER, f.clientA, jdbc -> jdbc.update(
                "UPDATE panoptes.integration SET status = 'REVOKED'")))
                .isInstanceOf(DataAccessException.class)
                .satisfies(e -> assertThat(TenantIsolationIT.sqlState(e)).isEqualTo("25006"));
    }

    @Test
    void resolutionPoliciesAreIneffectiveOnceATenantContextIsSet() {
        // Même si un code fautif posait les deux contextes dans une transaction, le contexte tenant prime :
        // les appartenances du même utilisateur dans l'autre établissement restent invisibles.
        List<UUID> seen = new TransactionTemplate(transactionManager).execute(s -> {
            appJdbc.queryForObject("SELECT set_config('app.principal_user_id', ?, true)", String.class, f.userMulti.toString());
            appJdbc.queryForObject("SELECT set_config('app.principal_issuer', ?, true)", String.class, TenantFixtures.ISSUER);
            appJdbc.queryForObject("SELECT set_config('app.principal_subject', ?, true)", String.class, f.subjectMulti);
            appJdbc.queryForObject("SELECT set_config('app.client_issuer', ?, true)", String.class, TenantFixtures.ISSUER);
            appJdbc.queryForObject("SELECT set_config('app.client_id', ?, true)", String.class, f.clientB);
            appJdbc.queryForObject("SELECT set_config('app.tenant_id', ?, true)", String.class, f.tenantA.toString());
            return appJdbc.queryForList("SELECT tenant_id FROM panoptes.tenant_membership WHERE user_id = ? "
                    + "UNION ALL SELECT tenant_id FROM panoptes.integration "
                    + "UNION ALL SELECT id FROM panoptes.tenant", UUID.class, f.userMulti);
        });
        assertThat(seen).containsOnly(f.tenantA);
    }

    @Test
    void platformRoleIsVisibleOnlyToItsHolder() {
        JdbcTemplate admin = PostgresTestDatabase.admin();
        admin.update("INSERT INTO panoptes.platform_role_assignment (user_id, role_code) VALUES (?, 'PLATFORM_ADMIN')",
                f.userB);
        List<String> holderRoles = db.resolveUser(TenantFixtures.ISSUER, f.subjectB, (jdbc, user) ->
                jdbc.queryForList("SELECT role_code FROM panoptes.platform_role_assignment", String.class));
        assertThat(holderRoles).containsExactly("PLATFORM_ADMIN");
        Integer seenByOther = db.resolveUser(TenantFixtures.ISSUER, f.subjectA, (jdbc, user) ->
                jdbc.queryForObject("SELECT count(*) FROM panoptes.platform_role_assignment", Integer.class));
        assertThat(seenByOther).isZero();
        Integer seenInTenant = db.inTenant(f.tenantB, jdbc ->
                jdbc.queryForObject("SELECT count(*) FROM panoptes.platform_role_assignment", Integer.class));
        assertThat(seenInTenant).isZero();
        // Un tenant_id d'établissement ne permet jamais d'attribuer un rôle de plateforme (portée).
        assertThatThrownBy(() -> admin.update(
                "INSERT INTO panoptes.platform_role_assignment (user_id, role_code) VALUES (?, 'TENANT_OWNER')", f.userA))
                .isInstanceOf(DataAccessException.class);
    }
}
