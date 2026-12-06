# infrastructure/identity

Fournisseur d'identité de développement : **Keycloak 26.8.2**, démarré par `docker-compose.yml` en mode `start-dev` (base H2 locale, volume `keycloak-data`). Ce mode n'est pas utilisable en production.

## Realm `panoptes-dev`

`realm/panoptes-dev-realm.json` est importé au premier démarrage (`--import-realm`). S'il existe déjà dans le volume, l'import est ignoré : après une modification du fichier, lancer `scripts/dev-reset.sh`.

**Données exclusivement fictives.** Aucun secret ni mot de passe n'est écrit dans le fichier : les valeurs `${VARIABLE}` sont remplacées par Keycloak à l'import, à partir des variables transmises au conteneur (copiées de `.env`, lui-même créé depuis `.env.example`).

| Élément | Valeur | Rôle |
|---|---|---|
| Émetteur | `http://localhost:${KEYCLOAK_PORT}/realms/panoptes-dev` | Fixé par `KC_HOSTNAME` : identique pour le navigateur et pour `platform-api`, qui joint Keycloak par `http://keycloak:8080` |
| `panoptes-bff` | Client confidentiel, Authorization Code + PKCE `S256` obligatoire | Connexion de la console par le BFF (lots suivants). URI de retour exacte `http://localhost:${PLATFORM_API_PORT}/bff/login/callback` |
| `panoptes-it-banque-fictive-a`, `panoptes-it-microfinance-fictive-b` | Clients confidentiels, Client Credentials | Une intégration machine par établissement fictif |
| Scope `panoptes-api-audience` | `aud = panoptes-api` | Un jeton sans cette audience sera refusé par l'API |
| Scopes `transactions:write`, `transactions:read`, `fraud_assessments:read` | Ceux du contrat public | Aucun autre scope n'est attribuable à un client machine |
| 8 utilisateurs (`plateforme.admin`, `a.proprietaire`, `a.admin`, `a.fraude`, `a.lcb`, `b.proprietaire`, `b.fraude`, `multi.tenant`) | Identifiants UUID fixes, adresses en `.example` | Amorçage des comptes de développement |

Désactivés : inscription, réinitialisation de mot de passe, flux implicite, grant mot de passe, device et CIBA. Protection contre la force brute active. Jeton d'accès : 5 min. Session : 15 min d'inactivité, 8 h au maximum. Refresh token à usage unique.

**Keycloak authentifie seulement.** Le realm ne définit ni rôle, ni groupe, ni claim de tenant : les établissements, les appartenances et les permissions sont tenus par PANOPTES et vérifiés à chaque requête. Un jeton valide ne suffit jamais à obtenir un accès.

À ce stade (PAN-002, lot A), `platform-api` ne valide pas encore les jetons : ce sera le cas aux lots suivants.

## Vérifications

| Commande | Ce qu'elle vérifie |
|---|---|
| `python3 tests/identity/check_realm.py` | Contrôle statique : aucun secret en clair, flux interdits désactivés, PKCE, URI exactes, durées, données fictives, variables fournies |
| `python3 -m unittest discover -s tests/identity -p "test_*.py"` | Le contrôle statique détecte bien chaque écart |
| `python3 tests/identity/keycloak_realm_smoke.py` (appelé par `tests/smoke/stack-smoke.sh`) | Sur le Keycloak réel : émetteur, signature RS256 vérifiée, audience, scopes, refus (mauvais secret, mot de passe, PKCE absent ou `plain`, implicite, URI non enregistrée), connexion d'un utilisateur fictif avec PKCE, code à usage unique, rotation du refresh token |

Console d'administration : http://127.0.0.1:8180 (identifiants de développement dans `.env`).
