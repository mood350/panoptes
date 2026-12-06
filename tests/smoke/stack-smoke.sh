#!/usr/bin/env bash
# Vérifie l'environnement Compose démarré : santé des services et isolement réseau.
set -euo pipefail
cd "$(dirname "$0")/../.."
API="http://127.0.0.1:${PLATFORM_API_PORT:-8080}"
KC="http://127.0.0.1:${KEYCLOAK_PORT:-8180}"
fail() { echo "ÉCHEC : $*" >&2; exit 1; }

curl -fsS "$API/actuator/health/liveness" | grep -q '"UP"' || fail "platform-api liveness"
curl -fsS "$API/actuator/health/readiness" | grep -q '"UP"' || fail "platform-api readiness (base incluse)"
[ "$(curl -s -o /dev/null -w '%{http_code}' "$API/actuator/env")" = 404 ] || fail "/actuator/env exposé"
curl -s "$API/inconnu" | grep -q '"code":"NOT_FOUND"' || fail "format d'erreur Problem Details"
curl -s -X DELETE "$API/actuator/health" | grep -q '"code":"METHOD_NOT_ALLOWED"' || fail "code d'erreur 405"
curl -fsS "$KC/realms/master" >/dev/null || fail "keycloak"
# Realm panoptes-dev sur le Keycloak réel : flux, jetons, refus (PAN-002 lot A ; obligatoire en CI).
python3 tests/identity/keycloak_realm_smoke.py || fail "realm Keycloak panoptes-dev"

# platform-api joint risk-engine par le réseau interne
docker compose exec -T platform-api bash -c 'exec 3<>/dev/tcp/risk-engine/8000' || fail "platform-api -> risk-engine"
# risk-engine ne joint pas PostgreSQL (aucun réseau commun) ni l'extérieur (réseau interne)
docker compose exec -T risk-engine python -c "import socket; socket.create_connection(('postgres', 5432), 3)" 2>/dev/null \
  && fail "risk-engine joint PostgreSQL" || true
docker compose exec -T risk-engine python -c "import socket; socket.create_connection(('1.1.1.1', 443), 3)" 2>/dev/null \
  && fail "risk-engine joint l'extérieur" || true
# platform-api se connecte avec le compte applicatif, sans droits d'administration ni contournement de la RLS
PSQL=(docker compose exec -T postgres psql -U "${POSTGRES_USER:-panoptes_admin}" -d "${POSTGRES_DB:-panoptes}" -tAc)
APP_ROLE="${PANOPTES_DB_APP_USER:-panoptes_app}"
"${PSQL[@]}" "select rolsuper or rolcreaterole or rolcreatedb or rolbypassrls from pg_roles where rolname='$APP_ROLE'" \
  | grep -qx f || fail "compte applicatif trop privilégié"
# Migrations appliquées par le compte de migration (PAN-002 lot B)
"${PSQL[@]}" "select installed_by from panoptes.flyway_schema_history where version in ('1','2') and success
  group by installed_by having count(*) = 2" \
  | grep -qx "${PANOPTES_DB_MIGRATOR_USER:-panoptes_migrator}" || fail "migrations V1/V2 absentes ou mal attribuées"
# RLS activée et forcée sur les tables d'identité, d'établissement et d'audit
"${PSQL[@]}" "select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='panoptes'
  and c.relname in ('tenant','user_account','tenant_membership','membership_role','platform_role_assignment','integration','audit_event')
  and c.relrowsecurity and c.relforcerowsecurity" | grep -qx 7 || fail "RLS absente ou non forcée"
# Le compte applicatif, sans contexte d'établissement, ne voit aucune ligne
"${PSQL[@]}" "set role $APP_ROLE; select (select count(*) from panoptes.tenant) + (select count(*) from panoptes.integration)" \
  | tail -1 | grep -qx 0 || fail "lignes visibles sans contexte tenant"
# Journal d'audit en ajout seul pour le compte applicatif (PAN-002 lot C)
"${PSQL[@]}" "select has_table_privilege('$APP_ROLE','panoptes.audit_event','UPDATE')
  or has_table_privilege('$APP_ROLE','panoptes.audit_event','DELETE')
  or has_table_privilege('$APP_ROLE','panoptes.audit_event','TRUNCATE')" | grep -qx f || fail "audit modifiable par l'application"

echo "Smoke test : OK"
