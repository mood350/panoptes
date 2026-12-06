-- PAN-002 lot C : journal d'audit métier en ajout seul (ADR-010, décision D-12).
-- Exécuté par le compte de migration, propriétaire de la table ; l'application n'a que INSERT et SELECT.
--
-- Ce que garantit ce journal, et ce qu'il ne garantit pas (ADR-010) :
--   - l'application ne peut ni modifier, ni supprimer, ni vider un événement (droits) ;
--   - des déclencheurs refusent UPDATE, DELETE et TRUNCATE même au propriétaire (erreur d'opérateur
--     ou de migration) ;
--   - le propriétaire peut désactiver ces déclencheurs et un administrateur de base peut tout
--     modifier, sans trace : le journal n'est PAS inaltérable. Détection d'altération : PAN-022.
--
-- Nouveau contexte, toujours en portée transactionnelle (set_config(..., true)) :
--   app.platform_scope = 'on'  transaction de plateforme (événements sans établissement).
-- Il est exclusif des autres contextes (contrôlé par l'application et par les politiques).

CREATE FUNCTION panoptes.current_platform_scope() RETURNS boolean
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT coalesce(current_setting('app.platform_scope', true), '') = 'on' $$;

REVOKE ALL ON FUNCTION panoptes.current_platform_scope() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION panoptes.current_platform_scope() TO "${appRole}";

-- Les champs textuels sont des codes ou des identifiants courts, jamais du contenu libre : un jeton,
-- un cookie ou un secret n'a pas la forme attendue et est refusé (l'application filtre aussi).
CREATE TABLE panoptes.audit_event (
    id             uuid        PRIMARY KEY,
    tenant_id      uuid        REFERENCES panoptes.tenant (id),
    occurred_at    timestamptz NOT NULL DEFAULT clock_timestamp(),
    actor_type     text        NOT NULL CHECK (actor_type IN ('USER', 'INTEGRATION', 'SYSTEM', 'BOOTSTRAP', 'ANONYMOUS')),
    actor_ref      text        CHECK (actor_ref ~ '^[A-Za-z0-9][A-Za-z0-9._:@-]{0,127}$'),
    action         text        NOT NULL CHECK (action ~ '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*){1,3}$'),
    target_type    text        CHECK (target_type ~ '^[a-z][a-z0-9_]{0,62}$'),
    target_ref     text        CHECK (target_ref ~ '^[A-Za-z0-9][A-Za-z0-9._:@-]{0,127}$'),
    outcome        text        NOT NULL CHECK (outcome IN ('SUCCESS', 'DENIED')),
    reason_code    text        CHECK (reason_code ~ '^[A-Z][A-Z0-9_]{0,62}$'),
    correlation_id uuid        NOT NULL,
    CHECK ((target_type IS NULL) = (target_ref IS NULL)),
    CHECK (outcome = 'DENIED' OR reason_code IS NULL),
    -- Défense en profondeur : aucun champ ne ressemble à un JWT (en-tête JSON encodé « eyJ »).
    CHECK (coalesce(actor_ref, '') !~ 'eyJ[A-Za-z0-9_-]{4,}' AND coalesce(target_ref, '') !~ 'eyJ[A-Za-z0-9_-]{4,}')
);

CREATE INDEX audit_event_tenant_time ON panoptes.audit_event (tenant_id, occurred_at);

-- Ajout seul, y compris pour le propriétaire (protection contre l'erreur, pas contre la malveillance).
CREATE FUNCTION panoptes.audit_event_append_only() RETURNS trigger
    LANGUAGE plpgsql SET search_path = pg_catalog
AS $$
BEGIN
    RAISE EXCEPTION 'audit_event est en ajout seul : % refusé', TG_OP
        USING ERRCODE = 'insufficient_privilege';
END
$$;

REVOKE ALL ON FUNCTION panoptes.audit_event_append_only() FROM PUBLIC;

CREATE TRIGGER audit_event_no_update_delete
    BEFORE UPDATE OR DELETE ON panoptes.audit_event
    FOR EACH ROW EXECUTE FUNCTION panoptes.audit_event_append_only();

CREATE TRIGGER audit_event_no_truncate
    BEFORE TRUNCATE ON panoptes.audit_event
    FOR EACH STATEMENT EXECUTE FUNCTION panoptes.audit_event_append_only();

ALTER TABLE panoptes.audit_event ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.audit_event FORCE ROW LEVEL SECURITY;

-- Un établissement ne lit et n'écrit que ses propres événements.
CREATE POLICY audit_event_isolation ON panoptes.audit_event
    USING (tenant_id = panoptes.current_tenant_id())
    WITH CHECK (tenant_id = panoptes.current_tenant_id());

-- Événements de plateforme (sans établissement) : seulement dans une transaction de plateforme, et
-- jamais en même temps qu'un contexte d'établissement. La permission de lecture est vérifiée par
-- l'application avant d'ouvrir cette transaction.
CREATE POLICY audit_event_platform ON panoptes.audit_event
    USING (tenant_id IS NULL AND panoptes.current_platform_scope() AND panoptes.current_tenant_id() IS NULL)
    WITH CHECK (tenant_id IS NULL AND panoptes.current_platform_scope() AND panoptes.current_tenant_id() IS NULL);

GRANT SELECT, INSERT ON panoptes.audit_event TO "${appRole}";
