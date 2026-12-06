package io.github.mood350.panoptes.platform.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mood350.panoptes.platform.audit.AuditEvent.ActorType;
import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import io.github.mood350.panoptes.platform.support.TenantFixtures;
import io.github.mood350.panoptes.platform.tenancy.DatabaseContext;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Lot C — journal d'audit (ADR-010) sur PostgreSQL réel, données synthétiques.
 * CA-C1 ajout seul ; CA-C2 atomicité avec l'action ; CA-C3 isolation ; CA-C4 aucun jeton.
 */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class AuditLogIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    DatabaseContext db;

    @Autowired
    AuditLog audit;

    /** Compte applicatif, hors de tout contexte. */
    @Autowired
    JdbcTemplate appJdbc;

    final JdbcTemplate admin = PostgresTestDatabase.admin();
    final JdbcTemplate migrator = new JdbcTemplate(PostgresTestDatabase.dataSource(
            PostgresTestDatabase.CONTAINER.getJdbcUrl(), PostgresTestDatabase.MIGRATOR_USER,
            PostgresTestDatabase.MIGRATOR_PASSWORD));

    TenantFixtures f;

    @BeforeEach
    void setUp() {
        f = TenantFixtures.create(admin);
    }

    // ----------------------------------------------------------------------------------- CA-C1

    @Test
    void c1_applicationCannotUpdateDeleteOrTruncate() {
        AuditEvent e = event(f.tenantA);
        db.inTenant(f.tenantA, jdbc -> {
            audit.record(jdbc, e);
            return null;
        });
        for (String sql : List.of(
                "UPDATE panoptes.audit_event SET action = 'tenant.member.remove' WHERE id = ?",
                "DELETE FROM panoptes.audit_event WHERE id = ?")) {
            assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(sql, e.id())))
                    .isInstanceOf(DataAccessException.class).rootCause().hasMessageContaining("permission denied");
        }
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> {
            jdbc.execute("TRUNCATE panoptes.audit_event");
            return null;
        })).isInstanceOf(DataAccessException.class).rootCause().hasMessageContaining("permission denied");
        assertThat(countById(e.id())).isEqualTo(1);
    }

    @Test
    void c1_triggersRefuseUpdateDeleteAndTruncateEvenForTheOwner() {
        AuditEvent e = event(f.tenantA);
        db.inTenant(f.tenantA, jdbc -> {
            audit.record(jdbc, e);
            return null;
        });
        assertThat(migrator.queryForObject(
                "SELECT tableowner FROM pg_tables WHERE schemaname = 'panoptes' AND tablename = 'audit_event'",
                String.class)).isEqualTo(PostgresTestDatabase.MIGRATOR_USER);
        // Le propriétaire est soumis à la RLS forcée : il pose le contexte de A pour voir la ligne,
        // dans la même instruction (une connexion par appel).
        String asOwnerInA = "SELECT set_config('app.tenant_id', '" + f.tenantA + "', false); ";
        for (String sql : List.of(
                "UPDATE panoptes.audit_event SET action = 'tenant.member.remove' WHERE id = '" + e.id() + "'",
                "DELETE FROM panoptes.audit_event WHERE id = '" + e.id() + "'",
                "TRUNCATE panoptes.audit_event")) {
            assertThatThrownBy(() -> migrator.execute(asOwnerInA + sql)).as(sql).rootCause().hasMessageContaining("ajout seul");
        }
        assertThat(countById(e.id())).isEqualTo(1);
        assertThat(admin.queryForList("SELECT tgname FROM pg_trigger WHERE tgrelid = 'panoptes.audit_event'::regclass"
                + " AND NOT tgisinternal AND tgenabled = 'O' ORDER BY tgname", String.class))
                .containsExactly("audit_event_no_truncate", "audit_event_no_update_delete");
    }

    // ----------------------------------------------------------------------------------- CA-C2

    @Test
    void c2_actionAndAuditAreCommittedTogether() {
        AuditEvent e = event(f.tenantA);
        db.inTenant(f.tenantA, jdbc -> {
            jdbc.update("INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'AUDITOR')",
                    f.tenantA, f.userA);
            audit.record(jdbc, e);
            return null;
        });
        assertThat(roleCount(f.tenantA, f.userA, "AUDITOR")).isEqualTo(1);
        assertThat(countById(e.id())).isEqualTo(1);
    }

    @Test
    void c2_auditFailureRollsBackTheAction() {
        AuditEvent existing = event(f.tenantA);
        db.inTenant(f.tenantA, jdbc -> {
            audit.record(jdbc, existing);
            return null;
        });
        // Écriture d'audit qui échoue (identifiant déjà utilisé) : le rôle ne doit pas être attribué.
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> {
            jdbc.update("INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'AUDITOR')",
                    f.tenantA, f.userA);
            audit.record(jdbc, existing);
            return null;
        })).isInstanceOf(DataAccessException.class);
        assertThat(roleCount(f.tenantA, f.userA, "AUDITOR")).isZero();
        // Audit destiné à un autre établissement : refusé par la RLS, action annulée aussi.
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> {
            jdbc.update("INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, 'AUDITOR')",
                    f.tenantA, f.userA);
            audit.record(jdbc, event(f.tenantB));
            return null;
        })).isInstanceOf(DataAccessException.class).rootCause().hasMessageContaining("row-level security");
        assertThat(roleCount(f.tenantA, f.userA, "AUDITOR")).isZero();
    }

    @Test
    void c2_actionAuditOutsideATransactionIsRefused() {
        assertThatThrownBy(() -> audit.record(appJdbc, event(f.tenantA)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("transaction de l'action");
    }

    // ----------------------------------------------------------------------------------- CA-C3 / T15

    @Test
    void c3_tenantsReadOnlyTheirOwnEventsAndPlatformEventsStayInPlatformScope() {
        AuditEvent a = event(f.tenantA);
        AuditEvent b = event(f.tenantB);
        AuditEvent platform = AuditEvent.success(null, ActorType.SYSTEM, null, "tenant.create", "tenant",
                f.tenantA.toString(), UUID.randomUUID());
        db.inTenant(f.tenantA, jdbc -> { audit.record(jdbc, a); return null; });
        db.inTenant(f.tenantB, jdbc -> { audit.record(jdbc, b); return null; });
        db.inPlatform(jdbc -> { audit.record(jdbc, platform); return null; });

        assertThat(visibleIds(f.tenantA)).contains(a.id()).doesNotContain(b.id(), platform.id());
        Integer targeted = db.inTenant(f.tenantA, jdbc -> jdbc.queryForObject(
                "SELECT count(*) FROM panoptes.audit_event WHERE tenant_id = ? OR tenant_id IS NULL", Integer.class,
                f.tenantB));
        assertThat(targeted).as("requête ciblant B ou la plateforme depuis A").isZero();
        assertThat(visibleIds(f.tenantB)).contains(b.id()).doesNotContain(a.id(), platform.id());
        List<UUID> platformView = db.inPlatform(jdbc -> jdbc.queryForList(
                "SELECT id FROM panoptes.audit_event", UUID.class));
        assertThat(platformView).contains(platform.id()).doesNotContain(a.id(), b.id());
        assertThat(appJdbc.queryForObject("SELECT count(*) FROM panoptes.audit_event", Integer.class))
                .as("sans contexte").isZero();
    }

    @Test
    void c3_noContextCanWriteOutsideItsScope() {
        AuditEvent platform = AuditEvent.success(null, ActorType.SYSTEM, null, "tenant.create", null, null,
                UUID.randomUUID());
        assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> { audit.record(jdbc, platform); return null; }))
                .rootCause().hasMessageContaining("row-level security");
        assertThatThrownBy(() -> db.inPlatform(jdbc -> { audit.record(jdbc, event(f.tenantA)); return null; }))
                .rootCause().hasMessageContaining("row-level security");
        assertThatThrownBy(() -> appJdbc.update("INSERT INTO panoptes.audit_event (id, actor_type, action, outcome,"
                + " correlation_id) VALUES (?, 'SYSTEM', 'tenant.create', 'SUCCESS', ?)", UUID.randomUUID(),
                UUID.randomUUID())).as("sans contexte").rootCause().hasMessageContaining("row-level security");
    }

    @Test
    void t15_crossTenantDenialIsRecordedInTheActorsTenantOnly() {
        AuditEvent denial = AuditEvent.denied(f.tenantA, ActorType.INTEGRATION, f.clientA, "transaction.read",
                "transaction", "tx-fictive-b-0001", "CROSS_TENANT", UUID.randomUUID());
        assertThat(audit.recordDenial(denial)).isTrue();
        assertThat(visibleIds(f.tenantA)).contains(denial.id());
        assertThat(visibleIds(f.tenantB)).doesNotContain(denial.id());
    }

    @Test
    void deniedWriteFailureKeepsTheRefusalAndLogsWithoutContent(CapturedOutput output) {
        // Établissement inexistant : l'écriture échoue (clé étrangère) ; le refus reste acquis.
        AuditEvent denial = AuditEvent.denied(UUID.randomUUID(), ActorType.INTEGRATION, "client-fictif-secret-ref",
                "transaction.read", "transaction", "tx-fictive-0002", "CROSS_TENANT", UUID.randomUUID());
        assertThat(audit.recordDenial(denial)).isFalse();
        assertThat(output).contains("Échec d'écriture d'un refus dans l'audit", denial.correlationId().toString())
                .doesNotContain("client-fictif-secret-ref", "tx-fictive-0002");
        assertThatThrownBy(() -> audit.recordDenial(event(f.tenantA))).isInstanceOf(IllegalArgumentException.class);
    }

    // ----------------------------------------------------------------------------------- CA-C4

    @Test
    void c4_databaseRefusesTokenLikeOrFreeTextValuesEvenIfTheApplicationCheckIsBypassed() {
        List<String> values = List.of(
                "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJmaWN0aWYifQ.c2lnbmF0dXJl",
                "__Host-panoptes_session=abc123",
                "Bearer abc");
        for (String value : values) {
            for (String column : List.of("actor_ref", "target_ref")) {
                String sql = "INSERT INTO panoptes.audit_event (id, tenant_id, actor_type, action, outcome, correlation_id, "
                        + column + (column.equals("target_ref") ? ", target_type" : "")
                        + ") VALUES (?, ?, 'USER', 'tenant.member.add', 'SUCCESS', ?, ?"
                        + (column.equals("target_ref") ? ", 'user'" : "") + ")";
                assertThatThrownBy(() -> db.inTenant(f.tenantA, jdbc -> jdbc.update(sql, UUID.randomUUID(), f.tenantA,
                        UUID.randomUUID(), value))).as(column).rootCause().hasMessageContaining("check constraint");
            }
        }
        // Aucune colonne ne peut porter de contenu libre : la table n'a que des codes et identifiants.
        assertThat(admin.queryForList("SELECT column_name FROM information_schema.columns WHERE table_schema = "
                + "'panoptes' AND table_name = 'audit_event' ORDER BY ordinal_position", String.class))
                .containsExactly("id", "tenant_id", "occurred_at", "actor_type", "actor_ref", "action", "target_type",
                        "target_ref", "outcome", "reason_code", "correlation_id");
    }

    // ----------------------------------------------------------------------------------- outils

    private AuditEvent event(UUID tenant) {
        return AuditEvent.success(tenant, ActorType.USER, f.userA.toString(), "tenant.member.add", "user",
                f.userA.toString(), UUID.randomUUID());
    }

    private List<UUID> visibleIds(UUID tenant) {
        return db.inTenant(tenant, jdbc -> jdbc.queryForList("SELECT id FROM panoptes.audit_event", UUID.class));
    }

    private int countById(UUID id) {
        Integer n = admin.queryForObject("SELECT count(*) FROM panoptes.audit_event WHERE id = ?", Integer.class, id);
        return n == null ? 0 : n;
    }

    private int roleCount(UUID tenant, UUID user, String role) {
        Integer n = admin.queryForObject("SELECT count(*) FROM panoptes.membership_role WHERE tenant_id = ? AND user_id = ?"
                + " AND role_code = ?", Integer.class, tenant, user, role);
        return n == null ? 0 : n;
    }
}
