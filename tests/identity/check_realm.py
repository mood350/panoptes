#!/usr/bin/env python3
"""Contrôle statique du realm Keycloak de développement (PAN-002, lot A).

Vérifie, sans démarrer Keycloak, que le realm versionné respecte les décisions de sécurité
(ADR-008, ADR-013) : aucun secret en clair, flux interdits désactivés, PKCE S256, URI exactes,
durées décidées, données fictives uniquement, placeholders tous fournis par l'environnement.

Bibliothèque standard uniquement. Usage : python tests/identity/check_realm.py
Code de sortie 0 si tout est conforme, 1 sinon (chaque écart est listé).
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REALM_FILE = ROOT / "infrastructure" / "identity" / "realm" / "panoptes-dev-realm.json"
ENV_EXAMPLE = ROOT / ".env.example"
COMPOSE_FILE = ROOT / "docker-compose.yml"

PLACEHOLDER = re.compile(r"^\$\{[A-Z][A-Z0-9_]*\}$")
PLACEHOLDER_ANYWHERE = re.compile(r"\$\{([A-Z][A-Z0-9_]*)\}")
UUID = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")

BFF_CLIENT = "panoptes-bff"
API_AUDIENCE = "panoptes-api"
# Décisions D-15 (rapport interne 20) : durées en secondes.
EXPECTED_REALM = {
    "sslRequired": "external",
    "registrationAllowed": False,
    "resetPasswordAllowed": False,
    "bruteForceProtected": True,
    "defaultSignatureAlgorithm": "RS256",
    "accessTokenLifespan": 300,
    "ssoSessionIdleTimeout": 900,
    "ssoSessionMaxLifespan": 28800,
    "revokeRefreshToken": True,
    "refreshTokenMaxReuse": 0,
}
# Scopes du contrat public (securitySchemes.oauth2) : un client machine ne peut porter que ceux-là.
PUBLIC_API_SCOPES = {"transactions:write", "transactions:read", "fraud_assessments:read"}
TECHNICAL_SCOPES = {"basic", "panoptes-api-audience"}
FICTIVE_EMAIL = re.compile(r"^[a-z0-9.]+@[a-z0-9-]+(\.[a-z0-9-]+)*\.example$")


def check_realm(
    realm: dict, env_names: set[str] | None = None, compose_env: set[str] | None = None
) -> list[str]:
    """Renvoie la liste des écarts (vide si conforme)."""
    errors: list[str] = []

    for key, expected in EXPECTED_REALM.items():
        if realm.get(key) != expected:
            errors.append(f"realm.{key} = {realm.get(key)!r}, attendu {expected!r}")
    if realm.get("realm") != "panoptes-dev":
        errors.append("le realm de développement doit s'appeler panoptes-dev")
    if realm.get("roles", {}).get("realm"):
        errors.append(
            "aucun rôle de realm ne doit être défini : les autorisations vivent dans PANOPTES (ADR-008)"
        )
    if realm.get("groups"):
        errors.append(
            "aucun groupe Keycloak ne doit être défini : les appartenances vivent dans PANOPTES (ADR-008)"
        )

    scopes = {s.get("name"): s for s in realm.get("clientScopes", [])}
    audience = scopes.get("panoptes-api-audience", {})
    if not any(
        m.get("protocolMapper") == "oidc-audience-mapper"
        and m.get("config", {}).get("included.custom.audience") == API_AUDIENCE
        and m.get("config", {}).get("access.token.claim") == "true"
        for m in audience.get("protocolMappers", [])
    ):
        errors.append("le scope panoptes-api-audience doit ajouter aud=panoptes-api au jeton d'accès")
    for scope in scopes.values():
        for mapper in scope.get("protocolMappers", []):
            claim = mapper.get("config", {}).get("claim.name", "")
            if "tenant" in claim.lower() or "role" in claim.lower():
                errors.append(
                    f"scope {scope['name']} : claim {claim!r} interdit (tenant et rôles hors du jeton)"
                )

    clients = realm.get("clients", [])
    ids = [c.get("clientId") for c in clients]
    if BFF_CLIENT not in ids:
        errors.append("client panoptes-bff absent")
    machine = [c for c in clients if c.get("serviceAccountsEnabled")]
    if len(machine) < 2:
        errors.append("au moins deux clients machine (deux établissements fictifs) sont attendus")

    for c in clients:
        cid = c.get("clientId", "?")
        if c.get("publicClient") is not False:
            errors.append(f"{cid} : doit être un client confidentiel (publicClient=false)")
        if c.get("implicitFlowEnabled") is not False:
            errors.append(f"{cid} : flux implicite doit être désactivé")
        if c.get("directAccessGrantsEnabled") is not False:
            errors.append(f"{cid} : grant mot de passe (direct access) doit être désactivé")
        if c.get("fullScopeAllowed") is not False:
            errors.append(f"{cid} : fullScopeAllowed doit être false")
        secret = c.get("secret")
        if not isinstance(secret, str) or not PLACEHOLDER.match(secret):
            errors.append(f"{cid} : le secret doit être un placeholder ${{VARIABLE}}, jamais une valeur")
        for uri in c.get("redirectUris", []) + c.get("webOrigins", []):
            if "*" in uri or uri == "+":
                errors.append(f"{cid} : URI {uri!r} interdite (joker)")
        attrs = c.get("attributes", {})
        for grant in ("oauth2.device.authorization.grant.enabled", "oidc.ciba.grant.enabled"):
            if attrs.get(grant) != "false":
                errors.append(f"{cid} : {grant} doit être false")
        default_scopes = set(c.get("defaultClientScopes", []))
        if "panoptes-api-audience" not in default_scopes:
            errors.append(f"{cid} : scope panoptes-api-audience manquant")

        if cid == BFF_CLIENT:
            if c.get("standardFlowEnabled") is not True or c.get("serviceAccountsEnabled") is not False:
                errors.append(f"{cid} : seul le flux Authorization Code doit être actif")
            if attrs.get("pkce.code.challenge.method") != "S256":
                errors.append(f"{cid} : PKCE S256 obligatoire")
            if not c.get("redirectUris"):
                errors.append(f"{cid} : URI de redirection exacte attendue")
            for uri in c.get("redirectUris", []):
                if not uri.endswith("/bff/login/callback"):
                    errors.append(f"{cid} : URI de redirection inattendue {uri!r}")
            if c.get("webOrigins"):
                errors.append(
                    f"{cid} : aucune origine CORS (le navigateur ne parle jamais à Keycloak en XHR)"
                )
        elif c.get("serviceAccountsEnabled"):
            if c.get("standardFlowEnabled") is not False:
                errors.append(f"{cid} : un client machine n'a pas de flux navigateur")
            if c.get("redirectUris"):
                errors.append(f"{cid} : un client machine n'a pas d'URI de redirection")
            all_scopes = default_scopes | set(c.get("optionalClientScopes", []))
            extra = all_scopes - PUBLIC_API_SCOPES - TECHNICAL_SCOPES
            if extra:
                errors.append(f"{cid} : scopes hors contrat public {sorted(extra)}")
        else:
            errors.append(f"{cid} : client inattendu (ni BFF ni machine)")

    users = realm.get("users", [])
    if not users:
        errors.append("utilisateurs fictifs attendus")
    for u in users:
        name = u.get("username", "?")
        if not UUID.match(str(u.get("id", ""))):
            errors.append(f"{name} : identifiant fixe UUID v4 attendu (amorçage, ADR-008)")
        if not FICTIVE_EMAIL.match(str(u.get("email", ""))):
            errors.append(f"{name} : adresse fictive en .example obligatoire")
        for cred in u.get("credentials", []):
            if not PLACEHOLDER.match(str(cred.get("value", ""))):
                errors.append(f"{name} : mot de passe en clair interdit (placeholder attendu)")
            if cred.get("hashedSaltedValue") or cred.get("secretData"):
                errors.append(f"{name} : empreinte de mot de passe interdite dans le dépôt")
        if u.get("realmRoles") or u.get("clientRoles") or u.get("groups"):
            errors.append(f"{name} : aucun rôle ni groupe Keycloak (autorisations dans PANOPTES)")

    placeholders = set(PLACEHOLDER_ANYWHERE.findall(json.dumps(realm)))
    if env_names is not None:
        missing = placeholders - env_names
        if missing:
            errors.append(f"placeholders absents de .env.example : {sorted(missing)}")
    if compose_env is not None:
        missing = placeholders - compose_env
        if missing:
            errors.append(f"placeholders non transmis au conteneur keycloak : {sorted(missing)}")
    return errors


def env_example_names(text: str) -> set[str]:
    return {
        line.split("=", 1)[0].strip() for line in text.splitlines() if re.match(r"^[A-Z][A-Z0-9_]*=", line)
    }


def compose_keycloak_env(text: str) -> set[str]:
    """Noms de variables du bloc environment du service keycloak (analyse simple, sans dépendance YAML)."""
    names: set[str] = set()
    in_kc = in_env = False
    for line in text.splitlines():
        if re.match(r"^  [a-z][a-z0-9-]*:\s*$", line):
            in_kc = line.strip() == "keycloak:"
            in_env = False
            continue
        if in_kc and re.match(r"^    environment:\s*$", line):
            in_env = True
            continue
        if in_env:
            m = re.match(r"^      ([A-Z][A-Z0-9_]*):", line)
            if m:
                names.add(m.group(1))
            elif re.match(r"^    \S", line):
                in_env = False
    return names


def main() -> int:
    realm = json.loads(REALM_FILE.read_text(encoding="utf-8"))
    errors = check_realm(
        realm,
        env_example_names(ENV_EXAMPLE.read_text(encoding="utf-8")),
        compose_keycloak_env(COMPOSE_FILE.read_text(encoding="utf-8")),
    )
    for e in errors:
        print(f"ÉCART : {e}", file=sys.stderr)
    if errors:
        return 1
    print(
        f"Realm {REALM_FILE.relative_to(ROOT)} : conforme "
        f"({len(realm['clients'])} clients, {len(realm['users'])} utilisateurs fictifs)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
