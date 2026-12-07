package io.github.mood350.panoptes.platform.audit;

import io.github.mood350.panoptes.platform.tenancy.DatabaseContext;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Écriture du journal d'audit (ADR-010).
 *
 * <ul>
 *   <li>{@link #record} : dans la transaction de l'action. Si l'écriture échoue, l'exception remonte
 *       et l'action est annulée avec elle.</li>
 *   <li>{@link #recordDenial} : refus d'accès, dans une transaction séparée (l'action n'a pas lieu),
 *       dans l'établissement de l'acteur. Si l'écriture échoue, le refus reste acquis (échec fermé)
 *       et l'échec est journalisé techniquement, sans le contenu de l'événement.</li>
 * </ul>
 */
@Component
public class AuditLog {

    private static final Logger LOG = LoggerFactory.getLogger(AuditLog.class);

    private static final String INSERT = """
            INSERT INTO panoptes.audit_event (id, tenant_id, actor_type, actor_ref, action, target_type,
                                              target_ref, outcome, reason_code, correlation_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    private final DatabaseContext database;

    public AuditLog(DatabaseContext database) {
        this.database = database;
    }

    /** Écrit {@code event} dans la transaction en cours, ouverte par {@link DatabaseContext}. */
    public void record(JdbcTemplate jdbc, AuditEvent event) {
        Objects.requireNonNull(event, "event");
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("L'audit d'une action s'écrit dans la transaction de l'action");
        }
        insert(jdbc, event);
    }

    /**
     * Écrit un refus d'accès dans sa propre transaction. À appeler hors de toute transaction, une fois
     * la décision de refus prise. Renvoie {@code false} si l'écriture a échoué ; la requête reste refusée.
     */
    public boolean recordDenial(AuditEvent event) {
        Objects.requireNonNull(event, "event");
        if (event.outcome() != AuditEvent.Outcome.DENIED) {
            throw new IllegalArgumentException("recordDenial n'accepte que des refus");
        }
        try {
            if (event.tenantId() == null) {
                database.inPlatform(jdbc -> insert(jdbc, event));
            } else {
                database.inTenant(event.tenantId(), jdbc -> insert(jdbc, event));
            }
            return true;
        } catch (RuntimeException e) {
            LOG.error("Échec d'écriture d'un refus dans l'audit (action={}, correlation_id={}, erreur={})",
                    event.action(), event.correlationId(), e.getClass().getSimpleName());
            return false;
        }
    }

    private static int insert(JdbcTemplate jdbc, AuditEvent e) {
        return jdbc.update(INSERT, e.id(), e.tenantId(), e.actorType().name(), e.actorRef(), e.action(),
                e.targetType(), e.targetRef(), e.outcome().name(), e.reasonCode(), e.correlationId());
    }
}
