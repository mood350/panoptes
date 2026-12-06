package io.github.mood350.panoptes.platform.support;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Jeu de données <b>synthétique</b> à deux établissements fictifs, créé par le superutilisateur
 * (préparation hors RLS). Chaque instance utilise des identifiants neufs : les tests ne se
 * marchent pas dessus et aucun nettoyage n'est nécessaire.
 */
public final class TenantFixtures {

    public static final String ISSUER = "http://localhost:8180/realms/panoptes-dev";

    public final UUID tenantA = UUID.randomUUID();
    public final UUID tenantB = UUID.randomUUID();
    /** Membre de A seulement. */
    public final UUID userA = UUID.randomUUID();
    /** Membre de B seulement. */
    public final UUID userB = UUID.randomUUID();
    /** Membre de A et de B. */
    public final UUID userMulti = UUID.randomUUID();
    public final UUID integrationA = UUID.randomUUID();
    public final UUID integrationB = UUID.randomUUID();
    public final String subjectA = "sub-" + userA;
    public final String subjectB = "sub-" + userB;
    public final String subjectMulti = "sub-" + userMulti;
    public final String clientA = "it-a-" + integrationA;
    public final String clientB = "it-b-" + integrationB;

    private TenantFixtures() {}

    public static TenantFixtures create(JdbcTemplate admin) {
        TenantFixtures f = new TenantFixtures();
        String suffix = f.tenantA.toString().substring(0, 8);
        tenant(admin, f.tenantA, "banque-fictive-a-" + suffix, "Banque Fictive A");
        tenant(admin, f.tenantB, "microfinance-fictive-b-" + suffix, "Microfinance Fictive B");
        user(admin, f.userA, f.subjectA, "Utilisatrice Fictive A");
        user(admin, f.userB, f.subjectB, "Utilisateur Fictif B");
        user(admin, f.userMulti, f.subjectMulti, "Utilisatrice Fictive Multi");
        membership(admin, f.tenantA, f.userA, List.of("FRAUD_ANALYST"));
        membership(admin, f.tenantB, f.userB, List.of("TENANT_ADMIN"));
        membership(admin, f.tenantA, f.userMulti, List.of("AUDITOR"));
        membership(admin, f.tenantB, f.userMulti, List.of("AML_ANALYST"));
        integration(admin, f.tenantA, f.integrationA, f.clientA);
        integration(admin, f.tenantB, f.integrationB, f.clientB);
        return f;
    }

    private static void tenant(JdbcTemplate admin, UUID id, String slug, String name) {
        admin.update("INSERT INTO panoptes.tenant (id, slug, display_name, status) VALUES (?, ?, ?, 'ACTIVE')",
                id, slug, name);
    }

    private static void user(JdbcTemplate admin, UUID id, String subject, String name) {
        admin.update("INSERT INTO panoptes.user_account (id, issuer, subject, display_name, status) "
                + "VALUES (?, ?, ?, ?, 'ACTIVE')", id, ISSUER, subject, name);
    }

    private static void membership(JdbcTemplate admin, UUID tenant, UUID user, List<String> roles) {
        admin.update("INSERT INTO panoptes.tenant_membership (tenant_id, user_id, status) VALUES (?, ?, 'ACTIVE')",
                tenant, user);
        for (String role : roles) {
            admin.update("INSERT INTO panoptes.membership_role (tenant_id, user_id, role_code) VALUES (?, ?, ?)",
                    tenant, user, role);
        }
    }

    private static void integration(JdbcTemplate admin, UUID tenant, UUID id, String clientId) {
        admin.update("INSERT INTO panoptes.integration (tenant_id, id, issuer, client_id, status, scopes) "
                + "VALUES (?, ?, ?, ?, 'ACTIVE', ARRAY['transactions:write','transactions:read'])",
                tenant, id, ISSUER, clientId);
    }
}
