package io.github.mood350.panoptes.platform.tenancy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Seul point d'accès à PostgreSQL pour les données isolées par établissement (ADR-003).
 *
 * <p>Chaque appel ouvre <b>sa propre transaction</b> et y pose le contexte avec
 * {@code set_config(..., true)} : le contexte disparaît au {@code COMMIT} comme au {@code ROLLBACK}
 * et ne survit jamais au retour de la connexion dans le pool.
 *
 * <ul>
 *   <li>{@link #inTenant} : transaction métier limitée à un établissement ;</li>
 *   <li>{@link #resolveUser} et {@link #resolveClient} : résolution d'un principal, en lecture seule,
 *       sans contexte tenant (D-09) ;</li>
 *   <li>{@link #inPlatform} : transaction de plateforme, sans établissement (événements d'audit de
 *       plateforme). L'appelant vérifie la permission de plateforme avant de l'ouvrir.</li>
 * </ul>
 *
 * <p>Les contextes sont exclusifs. Une transaction déjà active (imbrication) est refusée, et un
 * contexte trouvé au début d'une transaction (réglage de session laissé par un code fautif) est
 * refusé : la requête échoue au lieu de s'exécuter avec le contexte d'un autre établissement.
 */
@Component
public class DatabaseContext {

    static final List<String> CONTEXT_SETTINGS = List.of(
            "app.tenant_id", "app.principal_issuer", "app.principal_subject", "app.principal_user_id",
            "app.client_issuer", "app.client_id", "app.platform_scope");

    private final JdbcTemplate jdbc;
    private final TransactionTemplate readWrite;
    private final TransactionTemplate readOnly;

    public DatabaseContext(JdbcTemplate jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.readWrite = new TransactionTemplate(transactionManager);
        this.readWrite.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.readOnly.setReadOnly(true);
    }

    /** Exécute {@code work} dans une transaction limitée à l'établissement {@code tenantId}. */
    public <T> T inTenant(UUID tenantId, Function<JdbcTemplate, T> work) {
        Objects.requireNonNull(tenantId, "tenantId");
        return run(readWrite, () -> {
            set("app.tenant_id", tenantId.toString());
            return work.apply(jdbc);
        });
    }

    /** Exécute {@code work} dans une transaction de plateforme, sans contexte d'établissement. */
    public <T> T inPlatform(Function<JdbcTemplate, T> work) {
        return run(readWrite, () -> {
            set("app.platform_scope", "on");
            return work.apply(jdbc);
        });
    }

    /**
     * Résout une personne par (issuer, subject), en lecture seule et sans contexte tenant. Si le compte
     * existe, son identifiant interne est posé pour que ses appartenances et rôles deviennent lisibles.
     */
    public <T> T resolveUser(String issuer, String subject, BiFunction<JdbcTemplate, Optional<UUID>, T> work) {
        requireText(issuer, "issuer");
        requireText(subject, "subject");
        return run(readOnly, () -> {
            set("app.principal_issuer", issuer);
            set("app.principal_subject", subject);
            Optional<UUID> userId = jdbc.query(
                    "SELECT id FROM panoptes.user_account WHERE issuer = ? AND subject = ?",
                    (rs, i) -> rs.getObject(1, UUID.class), issuer, subject).stream().findFirst();
            userId.ifPresent(id -> set("app.principal_user_id", id.toString()));
            return work.apply(jdbc, userId);
        });
    }

    /** Résout une intégration machine par (issuer, client_id), en lecture seule et sans contexte tenant. */
    public <T> T resolveClient(String issuer, String clientId, Function<JdbcTemplate, T> work) {
        requireText(issuer, "issuer");
        requireText(clientId, "clientId");
        return run(readOnly, () -> {
            set("app.client_issuer", issuer);
            set("app.client_id", clientId);
            return work.apply(jdbc);
        });
    }

    private <T> T run(TransactionTemplate template, Supplier<T> body) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Contexte de base imbriqué refusé : une transaction est déjà active");
        }
        return template.execute(status -> {
            assertNoContext();
            return body.get();
        });
    }

    private void assertNoContext() {
        String sql = "SELECT " + String.join(", ", CONTEXT_SETTINGS.stream()
                .map(s -> "coalesce(current_setting('" + s + "', true), '')").toList());
        List<String> values = jdbc.queryForObject(sql, (rs, i) -> {
            List<String> v = new ArrayList<>();
            for (int c = 1; c <= CONTEXT_SETTINGS.size(); c++) {
                v.add(rs.getString(c));
            }
            return v;
        });
        if (values == null || values.stream().anyMatch(v -> !v.isEmpty())) {
            throw new IllegalStateException("Contexte résiduel détecté sur la connexion : transaction refusée");
        }
    }

    private void set(String name, String value) {
        jdbc.queryForObject("SELECT set_config(?, ?, true)", String.class, name, value);
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " obligatoire");
        }
    }
}
