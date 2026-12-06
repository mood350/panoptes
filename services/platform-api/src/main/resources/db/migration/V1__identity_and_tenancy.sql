-- PAN-002 lot B : identités, établissements (tenants), rôles et isolation par RLS.
-- Exécuté par le compte de migration (propriétaire du schéma « panoptes »), jamais par l'application.
-- Décisions : ADR-003 (isolation), ADR-008 (identité, rôles). Données exclusivement de référence :
-- aucun établissement ni utilisateur n'est créé ici.
--
-- Contextes posés par l'application, toujours en portée transactionnelle (set_config(..., true)) :
--   app.tenant_id            contexte d'un établissement (transactions métier) ;
--   app.principal_issuer,
--   app.principal_subject    résolution d'une personne (transaction en lecture seule) ;
--   app.principal_user_id    identifiant interne de cette personne, posé pendant la résolution ;
--   app.client_issuer,
--   app.client_id            résolution d'une intégration machine (transaction en lecture seule).
-- Les politiques de résolution ne s'appliquent qu'en l'absence de contexte tenant.

-- ---------------------------------------------------------------------------------------------
-- Fonctions de lecture du contexte (SECURITY INVOKER, search_path figé)
-- ---------------------------------------------------------------------------------------------
CREATE FUNCTION panoptes.current_tenant_id() RETURNS uuid
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.tenant_id', true), '')::uuid $$;

CREATE FUNCTION panoptes.current_principal_issuer() RETURNS text
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.principal_issuer', true), '') $$;

CREATE FUNCTION panoptes.current_principal_subject() RETURNS text
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.principal_subject', true), '') $$;

CREATE FUNCTION panoptes.current_principal_user_id() RETURNS uuid
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.principal_user_id', true), '')::uuid $$;

CREATE FUNCTION panoptes.current_client_issuer() RETURNS text
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.client_issuer', true), '') $$;

CREATE FUNCTION panoptes.current_client_id() RETURNS text
    LANGUAGE sql STABLE PARALLEL SAFE SET search_path = pg_catalog
AS $$ SELECT nullif(current_setting('app.client_id', true), '') $$;

REVOKE ALL ON FUNCTION panoptes.current_tenant_id(), panoptes.current_principal_issuer(),
    panoptes.current_principal_subject(), panoptes.current_principal_user_id(),
    panoptes.current_client_issuer(), panoptes.current_client_id() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION panoptes.current_tenant_id(), panoptes.current_principal_issuer(),
    panoptes.current_principal_subject(), panoptes.current_principal_user_id(),
    panoptes.current_client_issuer(), panoptes.current_client_id() TO "${appRole}";

-- ---------------------------------------------------------------------------------------------
-- Catalogue des rôles et permissions (données de référence, sans RLS, lecture seule pour l'app)
-- Matrice : documentation interne 04-securite §5 ; supervision par domaine (Q-20, ADR-008).
-- ---------------------------------------------------------------------------------------------
CREATE TABLE panoptes.role (
    code        text PRIMARY KEY CHECK (code ~ '^[A-Z][A-Z_]{1,62}$'),
    scope       text NOT NULL CHECK (scope IN ('PLATFORM', 'TENANT', 'INTEGRATION')),
    description text NOT NULL,
    UNIQUE (code, scope)
);

CREATE TABLE panoptes.permission (
    code        text PRIMARY KEY CHECK (code ~ '^[a-z][a-z_]*(\.[a-z][a-z_]*)+$'),
    description text NOT NULL
);

CREATE TABLE panoptes.role_permission (
    role_code       text NOT NULL REFERENCES panoptes.role (code),
    permission_code text NOT NULL REFERENCES panoptes.permission (code),
    PRIMARY KEY (role_code, permission_code)
);

INSERT INTO panoptes.permission (code, description) VALUES
    ('tenant.manage',          'Créer, suspendre et réactiver un établissement (sans accès au contenu)'),
    ('users.manage',           'Gérer les membres et leurs rôles dans l''établissement'),
    ('integrations.manage',    'Gérer les intégrations machine de l''établissement'),
    ('transactions.write',     'Soumettre des transactions'),
    ('transactions.read',      'Lire les transactions de l''établissement'),
    ('fraud.alerts.work',      'Traiter les alertes fraude'),
    ('fraud.assessments.read', 'Lire les résultats d''analyse fraude'),
    ('fraud.rules.approve',    'Approuver les règles fraude'),
    ('aml.alerts.work',        'Traiter les alertes AML'),
    ('aml.cases.read',         'Lire les dossiers AML'),
    ('aml.rules.approve',      'Approuver les règles AML'),
    ('audit.read',             'Lire le journal d''audit de l''établissement');

INSERT INTO panoptes.role (code, scope, description) VALUES
    ('PLATFORM_ADMIN',      'PLATFORM',    'Exploite les établissements ; aucun accès au contenu'),
    ('TENANT_OWNER',        'TENANT',      'Responsable du contrat ; nomme les administrateurs'),
    ('TENANT_ADMIN',        'TENANT',      'Utilisateurs, paramètres, intégrations ; pas d''accès AML'),
    ('FRAUD_ANALYST',       'TENANT',      'Alertes et dossiers fraude'),
    ('FRAUD_SUPERVISOR',    'TENANT',      'Supervision du domaine fraude'),
    ('AML_ANALYST',         'TENANT',      'Alertes et dossiers AML'),
    ('AML_SUPERVISOR',      'TENANT',      'Supervision du domaine AML'),
    ('COMPLIANCE_OFFICER',  'TENANT',      'Supervise l''AML ; approuve les règles AML'),
    ('AUDITOR',             'TENANT',      'Lecture seule, consultations auditées'),
    ('INTEGRATION_SERVICE', 'INTEGRATION', 'Système source d''un établissement (machine)');

INSERT INTO panoptes.role_permission (role_code, permission_code) VALUES
    ('PLATFORM_ADMIN',      'tenant.manage'),
    ('TENANT_OWNER',        'users.manage'),
    ('TENANT_OWNER',        'integrations.manage'),
    ('TENANT_OWNER',        'audit.read'),
    ('TENANT_ADMIN',        'users.manage'),
    ('TENANT_ADMIN',        'integrations.manage'),
    ('FRAUD_ANALYST',       'transactions.read'),
    ('FRAUD_ANALYST',       'fraud.alerts.work'),
    ('FRAUD_ANALYST',       'fraud.assessments.read'),
    ('FRAUD_SUPERVISOR',    'transactions.read'),
    ('FRAUD_SUPERVISOR',    'fraud.alerts.work'),
    ('FRAUD_SUPERVISOR',    'fraud.assessments.read'),
    ('FRAUD_SUPERVISOR',    'fraud.rules.approve'),
    ('AML_ANALYST',         'transactions.read'),
    ('AML_ANALYST',         'aml.alerts.work'),
    ('AML_ANALYST',         'aml.cases.read'),
    ('AML_SUPERVISOR',      'transactions.read'),
    ('AML_SUPERVISOR',      'aml.alerts.work'),
    ('AML_SUPERVISOR',      'aml.cases.read'),
    ('COMPLIANCE_OFFICER',  'transactions.read'),
    ('COMPLIANCE_OFFICER',  'aml.alerts.work'),
    ('COMPLIANCE_OFFICER',  'aml.cases.read'),
    ('COMPLIANCE_OFFICER',  'aml.rules.approve'),
    ('COMPLIANCE_OFFICER',  'audit.read'),
    ('AUDITOR',             'transactions.read'),
    ('AUDITOR',             'fraud.assessments.read'),
    ('AUDITOR',             'aml.cases.read'),
    ('AUDITOR',             'audit.read'),
    ('INTEGRATION_SERVICE', 'transactions.write'),
    ('INTEGRATION_SERVICE', 'transactions.read'),
    ('INTEGRATION_SERVICE', 'fraud.assessments.read');

-- ---------------------------------------------------------------------------------------------
-- Établissements et identités
-- ---------------------------------------------------------------------------------------------
CREATE TABLE panoptes.tenant (
    id           uuid PRIMARY KEY,
    slug         text NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9][a-z0-9-]{1,62}$'),
    display_name text NOT NULL CHECK (char_length(display_name) BETWEEN 1 AND 200),
    status       text NOT NULL CHECK (status IN ('PENDING_OWNER', 'ACTIVE', 'SUSPENDED')),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now()
);

-- Identité humaine = (issuer, subject) du fournisseur d'identité ; aucune adresse e-mail stockée.
CREATE TABLE panoptes.user_account (
    id           uuid PRIMARY KEY,
    issuer       text NOT NULL CHECK (char_length(issuer) BETWEEN 1 AND 500),
    subject      text NOT NULL CHECK (char_length(subject) BETWEEN 1 AND 255),
    display_name text CHECK (char_length(display_name) <= 200),
    status       text NOT NULL CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (issuer, subject)
);

CREATE TABLE panoptes.tenant_membership (
    tenant_id  uuid NOT NULL REFERENCES panoptes.tenant (id),
    user_id    uuid NOT NULL REFERENCES panoptes.user_account (id),
    status     text NOT NULL CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, user_id)
);
CREATE INDEX tenant_membership_user_idx ON panoptes.tenant_membership (user_id);

-- Rôle attribué dans un établissement : seul un rôle de portée TENANT est accepté (FK composite).
CREATE TABLE panoptes.membership_role (
    tenant_id  uuid NOT NULL,
    user_id    uuid NOT NULL,
    role_code  text NOT NULL,
    role_scope text NOT NULL DEFAULT 'TENANT' CHECK (role_scope = 'TENANT'),
    granted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, user_id, role_code),
    FOREIGN KEY (tenant_id, user_id) REFERENCES panoptes.tenant_membership (tenant_id, user_id) ON DELETE CASCADE,
    FOREIGN KEY (role_code, role_scope) REFERENCES panoptes.role (code, scope)
);
CREATE INDEX membership_role_user_idx ON panoptes.membership_role (user_id);

-- Rôle de plateforme (PLATFORM_ADMIN) : hors de tout établissement.
CREATE TABLE panoptes.platform_role_assignment (
    user_id    uuid NOT NULL REFERENCES panoptes.user_account (id),
    role_code  text NOT NULL,
    role_scope text NOT NULL DEFAULT 'PLATFORM' CHECK (role_scope = 'PLATFORM'),
    granted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_code),
    FOREIGN KEY (role_code, role_scope) REFERENCES panoptes.role (code, scope)
);

-- Intégration machine : un système source d'un établissement (H-12), identifié par (issuer, client_id).
CREATE TABLE panoptes.integration (
    tenant_id  uuid NOT NULL REFERENCES panoptes.tenant (id),
    id         uuid NOT NULL,
    issuer     text NOT NULL CHECK (char_length(issuer) BETWEEN 1 AND 500),
    client_id  text NOT NULL CHECK (char_length(client_id) BETWEEN 1 AND 255),
    status     text NOT NULL CHECK (status IN ('ACTIVE', 'REVOKED')),
    -- Scopes enregistrés : sous-ensemble des scopes du contrat public.
    scopes     text[] NOT NULL DEFAULT '{}'
        CHECK (scopes <@ ARRAY['transactions:write', 'transactions:read', 'fraud_assessments:read']::text[]),
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, id),
    UNIQUE (issuer, client_id)
);

-- ---------------------------------------------------------------------------------------------
-- Row-Level Security : activée ET forcée sur chaque table hors catalogue.
-- Politique d'isolation : contexte tenant. Politiques de résolution : SELECT seulement,
-- uniquement sans contexte tenant, limitées au principal (ADR-003, D-09).
-- ---------------------------------------------------------------------------------------------
ALTER TABLE panoptes.tenant ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.tenant FORCE ROW LEVEL SECURITY;
ALTER TABLE panoptes.user_account ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.user_account FORCE ROW LEVEL SECURITY;
ALTER TABLE panoptes.tenant_membership ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.tenant_membership FORCE ROW LEVEL SECURITY;
ALTER TABLE panoptes.membership_role ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.membership_role FORCE ROW LEVEL SECURITY;
ALTER TABLE panoptes.platform_role_assignment ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.platform_role_assignment FORCE ROW LEVEL SECURITY;
ALTER TABLE panoptes.integration ENABLE ROW LEVEL SECURITY;
ALTER TABLE panoptes.integration FORCE ROW LEVEL SECURITY;

-- tenant : l'établissement courant ; en résolution, ceux où le principal a une appartenance
-- ou une intégration (ces sous-requêtes sont elles-mêmes filtrées par leur RLS).
CREATE POLICY tenant_isolation ON panoptes.tenant
    USING (id = panoptes.current_tenant_id())
    WITH CHECK (id = panoptes.current_tenant_id());
CREATE POLICY tenant_resolution ON panoptes.tenant FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL
           AND (EXISTS (SELECT 1 FROM panoptes.tenant_membership m WHERE m.tenant_id = tenant.id)
                OR EXISTS (SELECT 1 FROM panoptes.integration i WHERE i.tenant_id = tenant.id)));

-- user_account : soi-même en résolution ; les membres de l'établissement courant sinon.
CREATE POLICY user_account_resolution ON panoptes.user_account FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL
           AND issuer = panoptes.current_principal_issuer()
           AND subject = panoptes.current_principal_subject());
CREATE POLICY user_account_tenant_members ON panoptes.user_account FOR SELECT
    USING (panoptes.current_tenant_id() IS NOT NULL
           AND EXISTS (SELECT 1 FROM panoptes.tenant_membership m WHERE m.user_id = user_account.id));

CREATE POLICY tenant_membership_isolation ON panoptes.tenant_membership
    USING (tenant_id = panoptes.current_tenant_id())
    WITH CHECK (tenant_id = panoptes.current_tenant_id());
CREATE POLICY tenant_membership_resolution ON panoptes.tenant_membership FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL AND user_id = panoptes.current_principal_user_id());

CREATE POLICY membership_role_isolation ON panoptes.membership_role
    USING (tenant_id = panoptes.current_tenant_id())
    WITH CHECK (tenant_id = panoptes.current_tenant_id());
CREATE POLICY membership_role_resolution ON panoptes.membership_role FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL AND user_id = panoptes.current_principal_user_id());

CREATE POLICY platform_role_assignment_resolution ON panoptes.platform_role_assignment FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL AND user_id = panoptes.current_principal_user_id());

CREATE POLICY integration_isolation ON panoptes.integration
    USING (tenant_id = panoptes.current_tenant_id())
    WITH CHECK (tenant_id = panoptes.current_tenant_id());
CREATE POLICY integration_resolution ON panoptes.integration FOR SELECT
    USING (panoptes.current_tenant_id() IS NULL
           AND issuer = panoptes.current_client_issuer()
           AND client_id = panoptes.current_client_id());

-- ---------------------------------------------------------------------------------------------
-- Droits du compte applicatif : strictement le nécessaire, jamais DELETE sauf retrait de rôle.
-- Création de comptes, d'établissements et amorçage : lots suivants, par décision explicite.
-- ---------------------------------------------------------------------------------------------
GRANT SELECT ON panoptes.role, panoptes.permission, panoptes.role_permission TO "${appRole}";
GRANT SELECT, INSERT, UPDATE ON panoptes.tenant TO "${appRole}";
GRANT SELECT ON panoptes.user_account TO "${appRole}";
GRANT SELECT, INSERT, UPDATE ON panoptes.tenant_membership TO "${appRole}";
GRANT SELECT, INSERT, DELETE ON panoptes.membership_role TO "${appRole}";
GRANT SELECT ON panoptes.platform_role_assignment TO "${appRole}";
GRANT SELECT, INSERT, UPDATE ON panoptes.integration TO "${appRole}";
