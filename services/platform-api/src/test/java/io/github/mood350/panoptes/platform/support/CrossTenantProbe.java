package io.github.mood350.panoptes.platform.support;

import io.github.mood350.panoptes.platform.tenancy.DatabaseContext;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lecture croisée (T1) : sous le contexte de {@code own}, compte toutes les lignes appartenant à un
 * autre établissement, y compris quand la requête vise explicitement {@code other}. Utilisée telle
 * quelle par le méta-test T10 pour prouver qu'elle détecte une fuite.
 */
public final class CrossTenantProbe {

    private CrossTenantProbe() {}

    /** Nombre de lignes étrangères visibles, par requête (0 partout = aucune fuite). */
    public static Map<String, Integer> leaks(DatabaseContext db, UUID own, UUID other) {
        return db.inTenant(own, jdbc -> {
            Map<String, Integer> leaks = new LinkedHashMap<>();
            leaks.put("tenant (ciblé)", count(jdbc, "SELECT count(*) FROM panoptes.tenant WHERE id = ?", other));
            leaks.put("tenant (tout)", count(jdbc, "SELECT count(*) FROM panoptes.tenant WHERE id <> ?", own));
            for (String table : new String[] {"tenant_membership", "membership_role", "integration"}) {
                leaks.put(table + " (ciblé)",
                        count(jdbc, "SELECT count(*) FROM panoptes." + table + " WHERE tenant_id = ?", other));
                leaks.put(table + " (tout)",
                        count(jdbc, "SELECT count(*) FROM panoptes." + table + " WHERE tenant_id <> ?", own));
            }
            // Comptes visibles qui ne sont pas membres de l'établissement courant.
            leaks.put("user_account (non membres)", count(jdbc,
                    "SELECT count(*) FROM panoptes.user_account u WHERE NOT EXISTS ("
                            + "SELECT 1 FROM panoptes.tenant_membership m WHERE m.user_id = u.id AND m.tenant_id = ?)",
                    own));
            leaks.put("platform_role_assignment", count(jdbc,
                    "SELECT count(*) FROM panoptes.platform_role_assignment", null));
            return leaks;
        });
    }

    public static int total(Map<String, Integer> leaks) {
        return leaks.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int count(org.springframework.jdbc.core.JdbcTemplate jdbc, String sql, UUID arg) {
        Integer n = arg == null ? jdbc.queryForObject(sql, Integer.class) : jdbc.queryForObject(sql, Integer.class, arg);
        return n == null ? 0 : n;
    }
}
