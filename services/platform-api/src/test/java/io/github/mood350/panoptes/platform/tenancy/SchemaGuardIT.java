package io.github.mood350.panoptes.platform.tenancy;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * T8 — contrôle du catalogue : toute table du schéma est soit dans la liste blanche explicite des
 * tables sans donnée d'établissement, soit protégée par une RLS activée, forcée et dotée de politiques.
 * Une nouvelle table oubliée fait échouer ce test.
 * T9 — privilèges : ni le compte applicatif ni le compte de migration ne peuvent contourner la RLS.
 */
@SpringBootTest
class SchemaGuardIT {

    /** Tables sans donnée d'établissement ni de personne : catalogue de référence et historique Flyway. */
    static final Set<String> GLOBAL_TABLES = Set.of("role", "permission", "role_permission", "flyway_schema_history");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    final JdbcTemplate admin = PostgresTestDatabase.admin();

    @Test
    void t8_everyNonCatalogTableHasForcedRlsAndPolicies() {
        List<Map<String, Object>> tables = admin.queryForList("""
                SELECT c.relname AS name, c.relrowsecurity AS rls, c.relforcerowsecurity AS forced,
                       (SELECT count(*) FROM pg_policies p WHERE p.schemaname = 'panoptes' AND p.tablename = c.relname) AS policies,
                       EXISTS (SELECT 1 FROM pg_attribute a WHERE a.attrelid = c.oid AND a.attname = 'tenant_id'
                               AND NOT a.attisdropped) AS has_tenant_id,
                       EXISTS (SELECT 1 FROM pg_policies p WHERE p.schemaname = 'panoptes' AND p.tablename = c.relname
                               AND p.cmd = 'ALL' AND p.qual LIKE '%current_tenant_id()%'
                               AND p.with_check LIKE '%current_tenant_id()%') AS isolation_policy
                FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE n.nspname = 'panoptes' AND c.relkind IN ('r', 'p')
                """);
        assertThat(tables).extracting(t -> t.get("name")).contains("tenant", "tenant_membership", "integration");
        for (Map<String, Object> t : tables) {
            String name = (String) t.get("name");
            if (GLOBAL_TABLES.contains(name)) {
                assertThat(t.get("has_tenant_id")).as(name + " : table globale sans tenant_id").isEqualTo(false);
                continue;
            }
            assertThat(t.get("rls")).as(name + " : RLS activée").isEqualTo(true);
            assertThat(t.get("forced")).as(name + " : RLS forcée").isEqualTo(true);
            assertThat(((Number) t.get("policies")).intValue()).as(name + " : politiques").isPositive();
            if (Boolean.TRUE.equals(t.get("has_tenant_id"))) {
                assertThat(t.get("isolation_policy")).as(name + " : politique d'isolation par tenant").isEqualTo(true);
            }
        }
        // Les politiques de résolution ne lisent que (SELECT) et seulement sans contexte tenant (D-09).
        List<Map<String, Object>> resolution = admin.queryForList(
                "SELECT tablename, cmd, qual FROM pg_policies WHERE schemaname = 'panoptes' AND policyname LIKE '%resolution'");
        assertThat(resolution).isNotEmpty().allSatisfy(p -> {
            assertThat(p.get("cmd")).as(p.get("tablename") + " : résolution en lecture seule").isEqualTo("SELECT");
            assertThat((String) p.get("qual")).as(p.get("tablename") + " : seulement sans contexte tenant")
                    .contains("current_tenant_id() IS NULL");
        });
    }

    @Test
    void t9_roleCannotBypassRls() {
        for (String role : List.of(PostgresTestDatabase.APP_USER, PostgresTestDatabase.MIGRATOR_USER)) {
            Map<String, Object> r = admin.queryForMap(
                    "SELECT rolsuper, rolbypassrls, rolcreaterole, rolcreatedb, rolreplication FROM pg_roles WHERE rolname = ?",
                    role);
            assertThat(r).as(role).containsEntry("rolsuper", false).containsEntry("rolbypassrls", false)
                    .containsEntry("rolcreaterole", false).containsEntry("rolcreatedb", false)
                    .containsEntry("rolreplication", false);
        }
        String app = PostgresTestDatabase.APP_USER;
        assertThat(admin.queryForObject("SELECT count(*) FROM pg_tables WHERE tableowner = ?", Integer.class, app))
                .as("le compte applicatif ne possède aucune table").isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM pg_namespace WHERE nspowner = (SELECT oid FROM pg_roles WHERE rolname = ?)",
                Integer.class, app)).as("ni aucun schéma").isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM pg_proc WHERE proowner = (SELECT oid FROM pg_roles WHERE rolname = ?)",
                Integer.class, app)).as("ni aucune fonction").isZero();
        for (String schema : List.of("panoptes", "public")) {
            assertThat(admin.queryForObject("SELECT has_schema_privilege(?, ?, 'CREATE')", Boolean.class, app, schema))
                    .as("aucun droit de création dans " + schema).isFalse();
        }
        assertThat(admin.queryForObject("SELECT has_database_privilege(?, current_database(), 'CREATE')", Boolean.class, app))
                .isFalse();
        // Tables protégées : toutes appartiennent au compte de migration.
        assertThat(admin.queryForList("SELECT DISTINCT tableowner FROM pg_tables WHERE schemaname = 'panoptes'", String.class))
                .containsExactly(PostgresTestDatabase.MIGRATOR_USER);
        // Catalogue en lecture seule pour l'application.
        for (String table : List.of("role", "permission", "role_permission")) {
            for (String privilege : List.of("INSERT", "UPDATE", "DELETE", "TRUNCATE")) {
                assertThat(admin.queryForObject("SELECT has_table_privilege(?, ?, ?)", Boolean.class, app,
                        "panoptes." + table, privilege)).as(table + " " + privilege).isFalse();
            }
        }
        // Journal d'audit en ajout seul pour l'application (ADR-010).
        for (String privilege : List.of("UPDATE", "DELETE", "TRUNCATE", "REFERENCES", "TRIGGER")) {
            assertThat(admin.queryForObject("SELECT has_table_privilege(?, 'panoptes.audit_event', ?)", Boolean.class,
                    app, privilege)).as("audit_event " + privilege).isFalse();
        }
        // Aucune suppression ni vidage sur les tables d'identité, sauf retrait d'un rôle.
        for (String table : List.of("tenant", "user_account", "tenant_membership", "integration", "platform_role_assignment")) {
            for (String privilege : List.of("DELETE", "TRUNCATE")) {
                assertThat(admin.queryForObject("SELECT has_table_privilege(?, ?, ?)", Boolean.class, app,
                        "panoptes." + table, privilege)).as(table + " " + privilege).isFalse();
            }
        }
    }
}
