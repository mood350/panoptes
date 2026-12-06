"""Tests du contrôle statique du realm : chaque écart interdit doit être détecté.

Bibliothèque standard uniquement : python -m unittest discover -s tests/identity -v
"""

from __future__ import annotations

import copy
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_realm as cr  # noqa: E402

REALM = json.loads(cr.REALM_FILE.read_text(encoding="utf-8"))
ENV = cr.env_example_names(cr.ENV_EXAMPLE.read_text(encoding="utf-8"))
COMPOSE_ENV = cr.compose_keycloak_env(cr.COMPOSE_FILE.read_text(encoding="utf-8"))


def client(realm: dict, client_id: str) -> dict:
    return next(c for c in realm["clients"] if c["clientId"] == client_id)


def machine(realm: dict) -> dict:
    return next(c for c in realm["clients"] if c.get("serviceAccountsEnabled"))


class VersionedRealmTest(unittest.TestCase):
    def test_versioned_realm_is_compliant(self) -> None:
        self.assertEqual(cr.check_realm(REALM, ENV, COMPOSE_ENV), [])

    def test_compose_passes_every_placeholder(self) -> None:
        self.assertTrue({"PANOPTES_OIDC_CLIENT_SECRET", "PANOPTES_DEV_USER_PASSWORD"} <= COMPOSE_ENV)


class ViolationsAreDetectedTest(unittest.TestCase):
    def assertDetected(self, mutate, fragment: str) -> None:
        realm = copy.deepcopy(REALM)
        mutate(realm)
        errors = cr.check_realm(realm, ENV, COMPOSE_ENV)
        self.assertTrue(any(fragment in e for e in errors), f"{fragment!r} non détecté : {errors}")

    def test_clear_client_secret(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff").__setitem__("secret", "s3cret"), "placeholder"
        )

    def test_clear_user_password(self) -> None:
        self.assertDetected(
            lambda r: r["users"][0]["credentials"][0].__setitem__("value", "Motdepasse123!"), "en clair"
        )

    def test_hashed_password(self) -> None:
        self.assertDetected(
            lambda r: r["users"][0]["credentials"][0].__setitem__("secretData", "{}"), "empreinte"
        )

    def test_implicit_flow(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff").__setitem__("implicitFlowEnabled", True), "implicite"
        )

    def test_password_grant(self) -> None:
        self.assertDetected(
            lambda r: machine(r).__setitem__("directAccessGrantsEnabled", True), "direct access"
        )

    def test_public_client(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff").__setitem__("publicClient", True), "confidentiel"
        )

    def test_pkce_missing_or_plain(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff")["attributes"].pop("pkce.code.challenge.method"), "PKCE"
        )
        self.assertDetected(
            lambda r: client(r, "panoptes-bff")["attributes"].__setitem__(
                "pkce.code.challenge.method", "plain"
            ),
            "PKCE",
        )

    def test_wildcard_redirect(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff").__setitem__("redirectUris", ["http://localhost:8080/*"]),
            "joker",
        )

    def test_cors_origin_on_bff(self) -> None:
        self.assertDetected(
            lambda r: client(r, "panoptes-bff").__setitem__("webOrigins", ["http://localhost:3000"]), "CORS"
        )

    def test_machine_with_browser_flow(self) -> None:
        self.assertDetected(lambda r: machine(r).__setitem__("standardFlowEnabled", True), "flux navigateur")

    def test_machine_scope_outside_public_contract(self) -> None:
        self.assertDetected(lambda r: machine(r)["optionalClientScopes"].append("admin:all"), "hors contrat")

    def test_missing_audience(self) -> None:
        self.assertDetected(
            lambda r: machine(r)["defaultClientScopes"].remove("panoptes-api-audience"), "audience"
        )

    def test_full_scope_allowed(self) -> None:
        self.assertDetected(lambda r: machine(r).__setitem__("fullScopeAllowed", True), "fullScopeAllowed")

    def test_tenant_claim_mapper(self) -> None:
        def add(r: dict) -> None:
            r["clientScopes"][0]["protocolMappers"].append(
                {
                    "name": "t",
                    "protocolMapper": "oidc-hardcoded-claim-mapper",
                    "config": {"claim.name": "tenant_id"},
                }
            )

        self.assertDetected(add, "tenant et rôles hors du jeton")

    def test_realm_roles_or_groups(self) -> None:
        self.assertDetected(
            lambda r: r.__setitem__("roles", {"realm": [{"name": "PLATFORM_ADMIN"}]}), "rôle de realm"
        )
        self.assertDetected(lambda r: r.__setitem__("groups", [{"name": "tenant-a"}]), "groupe")
        self.assertDetected(
            lambda r: r["users"][0].__setitem__("realmRoles", ["PLATFORM_ADMIN"]), "aucun rôle"
        )

    def test_real_looking_email(self) -> None:
        self.assertDetected(lambda r: r["users"][0].__setitem__("email", "jean.dupont@gmail.com"), ".example")

    def test_user_without_fixed_uuid(self) -> None:
        self.assertDetected(lambda r: r["users"][0].pop("id"), "UUID")

    def test_lifespans_and_policies(self) -> None:
        for key, bad in [
            ("accessTokenLifespan", 3600),
            ("ssoSessionIdleTimeout", 86400),
            ("ssoSessionMaxLifespan", 0),
            ("revokeRefreshToken", False),
            ("refreshTokenMaxReuse", 3),
            ("bruteForceProtected", False),
            ("registrationAllowed", True),
            ("sslRequired", "none"),
            ("defaultSignatureAlgorithm", "HS256"),
        ]:
            with self.subTest(key=key):
                self.assertDetected(lambda r, k=key, v=bad: r.__setitem__(k, v), key)

    def test_placeholder_not_provided(self) -> None:
        def add(r: dict) -> None:
            client(r, "panoptes-bff")["secret"] = "${UNDECLARED_SECRET}"  # noqa: S105 (placeholder, pas un secret)

        realm = copy.deepcopy(REALM)
        add(realm)
        errors = cr.check_realm(realm, ENV, COMPOSE_ENV)
        self.assertTrue(any(".env.example" in e for e in errors))
        self.assertTrue(any("conteneur keycloak" in e for e in errors))


if __name__ == "__main__":
    unittest.main()
