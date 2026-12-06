#!/usr/bin/env python3
"""Vérifications du realm panoptes-dev sur un Keycloak réel (PAN-002, lot A).

Lancé par tests/smoke/stack-smoke.sh une fois l'environnement Compose démarré : obligatoire en CI.
Bibliothèque standard uniquement. Les secrets de développement sont lus dans l'environnement
ou, à défaut, dans .env ; ils ne sont jamais affichés.
"""

from __future__ import annotations

import base64
import hashlib
import html
import json
import os
import re
import secrets
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar, DefaultCookiePolicy
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REALM = "panoptes-dev"
API_AUDIENCE = "panoptes-api"
PUBLIC_SCOPES = {"transactions:write", "transactions:read", "fraud_assessments:read"}
FORBIDDEN_CLAIMS = {"tenant_id", "tenant", "realm_access", "resource_access", "groups", "roles", "email"}
MACHINE_CLIENTS = {
    "panoptes-it-banque-fictive-a": "PANOPTES_DEV_INTEGRATION_A_SECRET",
    "panoptes-it-microfinance-fictive-b": "PANOPTES_DEV_INTEGRATION_B_SECRET",
}
BFF = "panoptes-bff"
# Utilisateur fictif du realm et son identifiant fixe (ADR-008, amorçage).
TEST_USER = ("a.fraude", "35f36529-3cdd-4cb6-8ed8-e796cc04bbf3")
SHA256_DIGEST_INFO = bytes.fromhex("3031300d060960864801650304020105000420")


def load_env() -> dict[str, str]:
    values: dict[str, str] = {}
    env_file = ROOT / ".env"
    if env_file.exists():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            m = re.match(r"^([A-Z][A-Z0-9_]*)=(.*)$", line)
            if m:
                values[m.group(1)] = m.group(2)
    values.update({k: v for k, v in os.environ.items() if re.match(r"^[A-Z][A-Z0-9_]*$", k)})
    return values


ENV = load_env()
KC_PORT = ENV.get("KEYCLOAK_PORT", "8180")
API_PORT = ENV.get("PLATFORM_API_PORT", "8080")
BASE = f"http://127.0.0.1:{KC_PORT}/realms/{REALM}"
PUBLIC_ISSUER = f"http://localhost:{KC_PORT}/realms/{REALM}"
REDIRECT_URI = f"http://localhost:{API_PORT}/bff/login/callback"

failures: list[str] = []
passed = 0


def check(condition: bool, label: str) -> None:
    global passed
    if condition:
        passed += 1
        print(f"  ok   {label}")
    else:
        failures.append(label)
        print(f"  ÉCHEC {label}")


class LocalhostSecureCookies(DefaultCookiePolicy):
    """Comme un navigateur : cookies « Secure » renvoyés à http://localhost (contexte sûr) seulement."""

    def return_ok_secure(self, cookie, request):  # noqa: ANN001
        return urllib.parse.urlparse(
            request.get_full_url()
        ).hostname == "localhost" or super().return_ok_secure(cookie, request)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):  # noqa: ANN002, ANN003
        return None


def opener(jar: CookieJar | None = None) -> urllib.request.OpenerDirector:
    handlers: list = [NoRedirect(), urllib.request.ProxyHandler({})]
    if jar is not None:
        handlers.append(urllib.request.HTTPCookieProcessor(jar))
    return urllib.request.build_opener(*handlers)


def http(method: str, url: str, data: dict | None = None, op: urllib.request.OpenerDirector | None = None):
    if urllib.parse.urlparse(url).scheme != "http" or urllib.parse.urlparse(url).hostname not in (
        "127.0.0.1",
        "localhost",
    ):
        raise ValueError(f"URL hors de l'environnement local : {url}")
    body = urllib.parse.urlencode(data).encode() if data is not None else None
    req = urllib.request.Request(url, data=body, method=method)  # noqa: S310 (schéma et hôte vérifiés ci-dessus)
    if body is not None:
        req.add_header("Content-Type", "application/x-www-form-urlencoded")
    try:
        with (op or opener()).open(req, timeout=15) as r:
            return r.status, dict(r.headers), r.read().decode()
    except urllib.error.HTTPError as e:
        return e.code, dict(e.headers), e.read().decode()


def b64d(s: str) -> bytes:
    return base64.urlsafe_b64decode(s + "=" * (-len(s) % 4))


def jwt_parts(token: str) -> tuple[dict, dict]:
    h, p, _ = token.split(".")
    return json.loads(b64d(h)), json.loads(b64d(p))


def rs256_valid(token: str, jwks: dict) -> bool:
    """Vérifie une signature RS256 (PKCS#1 v1.5) avec la clé du JWKS désignée par kid."""
    h, p, s = token.split(".")
    header = json.loads(b64d(h))
    if header.get("alg") != "RS256":
        return False
    key = next(
        (k for k in jwks.get("keys", []) if k.get("kid") == header.get("kid") and k.get("kty") == "RSA"), None
    )
    if key is None:
        return False
    n = int.from_bytes(b64d(key["n"]), "big")
    e = int.from_bytes(b64d(key["e"]), "big")
    k = (n.bit_length() + 7) // 8
    em = pow(int.from_bytes(b64d(s), "big"), e, n).to_bytes(k, "big")
    digest = hashlib.sha256(f"{h}.{p}".encode()).digest()
    expected = (
        b"\x00\x01"
        + b"\xff" * (k - 3 - len(SHA256_DIGEST_INFO) - len(digest))
        + b"\x00"
        + SHA256_DIGEST_INFO
        + digest
    )
    return secrets.compare_digest(em, expected)


def audience(claims: dict) -> set[str]:
    aud = claims.get("aud", [])
    return {aud} if isinstance(aud, str) else set(aud)


def token_request(data: dict) -> tuple[int, dict]:
    status, _, body = http("POST", f"{BASE}/protocol/openid-connect/token", data)
    try:
        return status, json.loads(body)
    except json.JSONDecodeError:
        return status, {}


def pkce() -> tuple[str, str]:
    verifier = secrets.token_urlsafe(48)
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).rstrip(b"=").decode()
    return verifier, challenge


def auth_url(base_url: str = BASE, **params: str) -> str:
    base = {
        "client_id": BFF,
        "response_type": "code",
        "redirect_uri": REDIRECT_URI,
        "scope": "openid",
        "state": "st",
    }
    base.update(params)
    return f"{base_url}/protocol/openid-connect/auth?" + urllib.parse.urlencode(
        {k: v for k, v in base.items() if v}
    )


def login(username: str, password: str) -> tuple[str | None, str]:
    """Parcours navigateur Code + PKCE S256 ; renvoie (code, verifier)."""
    verifier, challenge = pkce()
    op = opener(CookieJar(policy=LocalhostSecureCookies()))
    # Parcours navigateur sur l'URL publique : les cookies de Keycloak sont émis pour cet hôte.
    status, _, page = http(
        "GET",
        auth_url(PUBLIC_ISSUER, code_challenge=challenge, code_challenge_method="S256", nonce="n1"),
        op=op,
    )
    m = re.search(r'<form[^>]*id="kc-form-login"[^>]*action="([^"]+)"', page)
    if status != 200 or not m:
        return None, verifier
    status, headers, _ = http(
        "POST", html.unescape(m.group(1)), {"username": username, "password": password}, op=op
    )
    location = headers.get("Location", "")
    if status != 302 or not location.startswith(REDIRECT_URI):
        return None, verifier
    query = urllib.parse.parse_qs(urllib.parse.urlparse(location).query)
    return (query.get("code") or [None])[0], verifier


def main() -> int:
    for name in ["PANOPTES_OIDC_CLIENT_SECRET", "PANOPTES_DEV_USER_PASSWORD", *MACHINE_CLIENTS.values()]:
        if not ENV.get(name):
            print(f"Variable {name} absente (.env ou environnement)", file=sys.stderr)
            return 1

    print("Découverte OIDC et clés")
    status, _, body = http("GET", f"{BASE}/.well-known/openid-configuration")
    check(status == 200, "document de découverte du realm panoptes-dev")
    disco = json.loads(body) if status == 200 else {}
    check(
        disco.get("issuer") == PUBLIC_ISSUER, f"émetteur public fixe {PUBLIC_ISSUER} (même depuis 127.0.0.1)"
    )
    check("S256" in disco.get("code_challenge_methods_supported", []), "PKCE S256 proposé")
    status, _, body = http("GET", f"{BASE}/protocol/openid-connect/certs")
    jwks = json.loads(body) if status == 200 else {}
    check(
        any(k.get("alg") == "RS256" and k.get("use") == "sig" for k in jwks.get("keys", [])),
        "clé de signature RS256 publiée",
    )

    print("Clients machine (Client Credentials)")
    for client_id, secret_var in MACHINE_CLIENTS.items():
        status, tok = token_request(
            {"grant_type": "client_credentials", "client_id": client_id, "client_secret": ENV[secret_var]}
        )
        check(status == 200 and "access_token" in tok, f"{client_id} : jeton obtenu")
        if "access_token" not in tok:
            continue
        at = tok["access_token"]
        header, claims = jwt_parts(at)
        check(header.get("alg") == "RS256", f"{client_id} : algorithme RS256")
        check(rs256_valid(at, jwks), f"{client_id} : signature vérifiée avec le JWKS")
        h, p, s = at.split(".")
        forged = dict(claims, azp="panoptes-it-autre")
        forged_token = (
            f"{h}.{base64.urlsafe_b64encode(json.dumps(forged).encode()).rstrip(b'=').decode()}.{s}"
        )
        check(
            not rs256_valid(forged_token, jwks),
            f"{client_id} : jeton modifié détecté (vérificateur effectif)",
        )
        check(claims.get("iss") == PUBLIC_ISSUER, f"{client_id} : iss = émetteur public")
        check(audience(claims) == {API_AUDIENCE}, f"{client_id} : aud = panoptes-api uniquement")
        check(claims.get("azp") == client_id, f"{client_id} : azp = identifiant du client")
        check(claims.get("exp", 0) - claims.get("iat", 0) == 300, f"{client_id} : durée de vie 5 min")
        check(
            set(tok.get("scope", "").split()) <= PUBLIC_SCOPES,
            f"{client_id} : scopes du contrat public seulement",
        )
        check(not (FORBIDDEN_CLAIMS & claims.keys()), f"{client_id} : aucun claim de tenant, rôle ou e-mail")
        check("refresh_token" not in tok, f"{client_id} : pas de refresh token")
        status, err = token_request(
            {"grant_type": "client_credentials", "client_id": client_id, "client_secret": "mauvais-secret"}
        )
        check(status == 401 and "access_token" not in err, f"{client_id} : mauvais secret refusé (401)")
        status, err = token_request(
            {
                "grant_type": "password",
                "client_id": client_id,
                "client_secret": ENV[secret_var],
                "username": TEST_USER[0],
                "password": ENV["PANOPTES_DEV_USER_PASSWORD"],
            }
        )
        check(status in (400, 401) and "access_token" not in err, f"{client_id} : grant mot de passe refusé")

    print("Client BFF (Authorization Code + PKCE)")
    bff_secret = ENV["PANOPTES_OIDC_CLIENT_SECRET"]
    status, err = token_request(
        {"grant_type": "client_credentials", "client_id": BFF, "client_secret": bff_secret}
    )
    check(status in (400, 401) and "access_token" not in err, "BFF : Client Credentials refusé")
    status, err = token_request(
        {
            "grant_type": "password",
            "client_id": BFF,
            "client_secret": bff_secret,
            "username": TEST_USER[0],
            "password": ENV["PANOPTES_DEV_USER_PASSWORD"],
        }
    )
    check(status in (400, 401) and "access_token" not in err, "BFF : grant mot de passe refusé")

    def auth_error(url: str) -> str:
        status, headers, _ = http("GET", url)
        location = headers.get("Location", "")
        if status == 302 and location.startswith(REDIRECT_URI):
            parsed = urllib.parse.urlparse(location)
            params = urllib.parse.parse_qs(parsed.query) | urllib.parse.parse_qs(parsed.fragment)
            return (params.get("error") or [""])[0]
        return f"http-{status}"

    _, challenge = pkce()
    check(auth_error(auth_url()) == "invalid_request", "BFF : demande sans PKCE refusée")
    check(
        auth_error(auth_url(code_challenge="a" * 43, code_challenge_method="plain")) == "invalid_request",
        "BFF : PKCE plain refusé",
    )
    check(
        auth_error(auth_url(response_type="token", code_challenge=challenge, code_challenge_method="S256"))
        == "unauthorized_client",
        "BFF : flux implicite refusé",
    )
    status, headers, _ = http(
        "GET",
        auth_url(
            redirect_uri="http://localhost:9999/evil", code_challenge=challenge, code_challenge_method="S256"
        ),
    )
    check(
        status == 400 and "Location" not in headers,
        "BFF : URI de redirection non enregistrée refusée sans redirection",
    )

    code, _ = login(TEST_USER[0], "mot-de-passe-faux-123")
    check(code is None, "utilisateur fictif : mauvais mot de passe refusé")
    code, verifier = login(TEST_USER[0], ENV["PANOPTES_DEV_USER_PASSWORD"])
    check(code is not None, "utilisateur fictif : connexion Code + PKCE S256")
    if code:
        exchange = {
            "grant_type": "authorization_code",
            "client_id": BFF,
            "client_secret": bff_secret,
            "code": code,
            "redirect_uri": REDIRECT_URI,
        }
        status, err = token_request(dict(exchange, code_verifier="x" * 50))
        check(
            status == 400 and "access_token" not in err,
            "échange du code avec un mauvais code_verifier refusé",
        )
        code, verifier = login(TEST_USER[0], ENV["PANOPTES_DEV_USER_PASSWORD"])
        exchange["code"] = code or ""
        status, tok = token_request(dict(exchange, code_verifier=verifier))
        check(
            status == 200 and {"access_token", "id_token", "refresh_token"} <= tok.keys(),
            "échange du code avec PKCE",
        )
        if status == 200:
            _, id_claims = jwt_parts(tok["id_token"])
            _, at_claims = jwt_parts(tok["access_token"])
            check(rs256_valid(tok["access_token"], jwks), "jeton d'accès humain : signature vérifiée")
            check(id_claims.get("sub") == TEST_USER[1], "sub = identifiant fixe de l'utilisateur fictif")
            check(id_claims.get("nonce") == "n1", "nonce restitué dans le jeton d'identité")
            check(API_AUDIENCE in audience(at_claims), "jeton d'accès humain : aud contient panoptes-api")
            check(
                not (FORBIDDEN_CLAIMS & at_claims.keys()),
                "jeton d'accès humain : aucun claim de tenant, rôle ou e-mail",
            )
            check(at_claims.get("exp", 0) - at_claims.get("iat", 0) == 300, "jeton d'accès humain : 5 min")
            rt1 = tok["refresh_token"]
            refresh = {"grant_type": "refresh_token", "client_id": BFF, "client_secret": bff_secret}
            status, tok2 = token_request(dict(refresh, refresh_token=rt1))
            check(status == 200 and tok2.get("refresh_token") not in (None, rt1), "refresh token : rotation")
            time.sleep(1)
            status, err = token_request(dict(refresh, refresh_token=rt1))
            check(
                status == 400 and err.get("error") == "invalid_grant", "refresh token : réutilisation refusée"
            )
            status, err = token_request(dict(exchange, code_verifier=verifier))
            check(status == 400 and "access_token" not in err, "code d'autorisation à usage unique")

    print(f"\nKeycloak réel : {passed} contrôles réussis, {len(failures)} échec(s)")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
