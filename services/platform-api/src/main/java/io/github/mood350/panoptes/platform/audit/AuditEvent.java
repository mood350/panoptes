package io.github.mood350.panoptes.platform.audit;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Événement du journal d'audit métier (ADR-010). Ne contient que des codes et des identifiants
 * courts : jamais de contenu, de jeton, de cookie ni de secret. Les formats sont vérifiés ici et,
 * en défense en profondeur, par les contraintes de la table {@code audit_event}.
 *
 * @param tenantId établissement concerné, {@code null} pour un événement de plateforme
 * @param actorRef identifiant interne de la personne, {@code client_id} de l'intégration, ou {@code null}
 * @param action code de l'action, par exemple {@code tenant.member.add}
 * @param reasonCode motif d'un refus, par exemple {@code CROSS_TENANT}, seulement si {@code DENIED}
 */
public record AuditEvent(
        UUID id,
        UUID tenantId,
        ActorType actorType,
        String actorRef,
        String action,
        String targetType,
        String targetRef,
        Outcome outcome,
        String reasonCode,
        UUID correlationId) {

    public enum ActorType { USER, INTEGRATION, SYSTEM, BOOTSTRAP, ANONYMOUS }

    public enum Outcome { SUCCESS, DENIED }

    private static final Pattern REF = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:@-]{0,127}");
    private static final Pattern ACTION = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){1,3}");
    private static final Pattern TARGET_TYPE = Pattern.compile("[a-z][a-z0-9_]{0,62}");
    private static final Pattern REASON = Pattern.compile("[A-Z][A-Z0-9_]{0,62}");
    /** En-tête JSON encodé en base64url, présent au début de tout JWT. */
    private static final Pattern JWT_LIKE = Pattern.compile("eyJ[A-Za-z0-9_-]{4,}");

    public AuditEvent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(actorType, "actorType");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(correlationId, "correlationId");
        check(action, ACTION, "action", false);
        check(actorRef, REF, "actorRef", true);
        check(targetType, TARGET_TYPE, "targetType", true);
        check(targetRef, REF, "targetRef", true);
        check(reasonCode, REASON, "reasonCode", true);
        if ((targetType == null) != (targetRef == null)) {
            throw new IllegalArgumentException("targetType et targetRef vont ensemble");
        }
        if (outcome == Outcome.SUCCESS && reasonCode != null) {
            throw new IllegalArgumentException("reasonCode réservé aux refus");
        }
    }

    /** Événement d'une action réussie. */
    public static AuditEvent success(UUID tenantId, ActorType actorType, String actorRef, String action,
            String targetType, String targetRef, UUID correlationId) {
        return new AuditEvent(UUID.randomUUID(), tenantId, actorType, actorRef, action, targetType, targetRef,
                Outcome.SUCCESS, null, correlationId);
    }

    /** Événement d'un refus d'accès ; {@code tenantId} est l'établissement de l'acteur, pas celui visé. */
    public static AuditEvent denied(UUID tenantId, ActorType actorType, String actorRef, String action,
            String targetType, String targetRef, String reasonCode, UUID correlationId) {
        return new AuditEvent(UUID.randomUUID(), tenantId, actorType, actorRef, action, targetType, targetRef,
                Outcome.DENIED, Objects.requireNonNull(reasonCode, "reasonCode"), correlationId);
    }

    private static void check(String value, Pattern format, String name, boolean optional) {
        if (value == null) {
            if (optional) {
                return;
            }
            throw new IllegalArgumentException(name + " obligatoire");
        }
        // Le message ne reprend jamais la valeur : elle peut être un jeton transmis par erreur.
        if (!format.matcher(value).matches() || JWT_LIKE.matcher(value).find()) {
            throw new IllegalArgumentException(name + " : format refusé");
        }
    }
}
