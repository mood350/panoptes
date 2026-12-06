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
# platform-api se connecte avec le compte applicatif, sans droits d'administration
docker compose exec -T postgres psql -U "${POSTGRES_USER:-panoptes_admin}" -d "${POSTGRES_DB:-panoptes}" -tAc \
  "select rolsuper or rolcreaterole or rolcreatedb from pg_roles where rolname='${PANOPTES_DB_APP_USER:-panoptes_app}'" \
  | grep -qx f || fail "compte applicatif trop privilégié"

echo "Smoke test : OK"
