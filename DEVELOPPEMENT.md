# Développement local

Socle technique PANOPTES (PAN-001). Aucune fonctionnalité métier n'est encore implémentée : seuls le squelette des services, leurs sondes de santé et l'environnement local existent.

## Structure

```text
apps/console/            réservé à la console Next.js (PAN-008), vide
services/platform-api/   Java 25, Spring Boot 4.2 : API, futur BFF, accès PostgreSQL
services/risk-engine/    Python 3.14, FastAPI : calcul statistique, SANS accès à la base
infrastructure/
  database/              scripts d'initialisation PostgreSQL
  identity/              Keycloak de développement, realm panoptes-dev (PAN-002)
  docker/                conventions des images
contracts/openapi/internal/   contrats internes (à venir)
scripts/                 démarrage, arrêt, remise à zéro
tests/smoke/             vérification de l'environnement Compose
docker-compose.yml       environnement local complet
```

## Prérequis

| Outil | Version |
|---|---|
| Docker Desktop / Docker Engine avec Compose v2 | Compose ≥ 2.20 (option `--wait`) |
| Java (JDK) | 25 — uniquement pour lancer les tests hors Docker |
| Python | 3.14 — idem |
| Node.js | 26.14.0 (`.nvmrc`) — uniquement à partir de PAN-008 |
| Bash | Git Bash sous Windows |

Maven n'a pas à être installé : utiliser `./mvnw` (Maven 3.9.16, archive vérifiée par SHA-256).

## Démarrer

```bash
cp .env.example .env              # valeurs locales fictives ; .env est ignoré par Git
docker compose up -d --build --wait
bash tests/smoke/stack-smoke.sh
```

Ou `bash scripts/dev-up.sh`. Le premier démarrage télécharge les images et les dépendances (plusieurs minutes, environ 3 Go).

| Service | Adresse | Rôle |
|---|---|---|
| platform-api | http://127.0.0.1:8080/actuator/health/readiness | API ; prête quand PostgreSQL répond |
| Keycloak | http://127.0.0.1:8180 | fournisseur d'identité de développement ; realm `panoptes-dev` (voir `infrastructure/identity/README.md`) |
| PostgreSQL | non publié : `docker compose exec postgres psql -U panoptes_admin -d panoptes` | base |
| risk-engine | non publié : réseau interne seulement | calcul |

Les ports sont liés à `127.0.0.1` uniquement. Les ports de l'API et de Keycloak se changent dans `.env`.

## Arrêter, remettre à zéro

```bash
bash scripts/dev-down.sh          # arrête, conserve les données
bash scripts/dev-reset.sh         # arrête et SUPPRIME les volumes locaux (confirmation demandée)
```

## Tests

```bash
cd services/platform-api && ./mvnw verify      # unitaires + intégration (PostgreSQL via Testcontainers : Docker requis)
cd services/risk-engine
python -m venv .venv && .venv/bin/pip install --no-deps --require-hashes -r requirements-dev.txt   # Windows : .venv/Scripts/
.venv/bin/python -m ruff check . && .venv/bin/python -m ruff format --check . && .venv/bin/python -m pytest
cd ../..                                        # contrat public et exemples (depuis la racine)
python -m venv tests/contracts/.venv && tests/contracts/.venv/bin/pip install --no-deps --require-hashes -r tests/contracts/requirements.txt
tests/contracts/.venv/bin/python tests/contracts/validate_contracts.py
python3 tests/identity/check_realm.py           # realm Keycloak : contrôle statique (bibliothèque standard)
python3 -m unittest discover -s tests/identity -p "test_*.py"
```

Le smoke test (`tests/smoke/stack-smoke.sh`) exécute en plus `tests/identity/keycloak_realm_smoke.py` contre le Keycloak démarré par Compose.

La CI (`.github/workflows/ci.yml`) lance ces commandes puis l'environnement Compose et le smoke test, avec des droits en lecture seule et sans secret.

## Règles de l'environnement local

- **Aucune donnée réelle** : données synthétiques uniquement.
- Le realm Keycloak versionné ne contient aucun secret : ses valeurs `${...}` viennent de `.env`. Après une modification du realm, `scripts/dev-reset.sh` (l'import est ignoré si le realm existe déjà).
- Les mots de passe de `.env.example` sont fictifs et propres au poste ; ne jamais les réutiliser ailleurs. `.env` n'est jamais versionné.
- `risk-engine` et PostgreSQL ne partagent aucun réseau : le service Python ne peut pas joindre la base (vérifié par le smoke test et par un test Python).
- `platform-api` se connecte avec un compte sans droits d'administration, soumis à la RLS ; les migrations Flyway passent par un compte de migration distinct (`infrastructure/database/README.md`).
- Après une mise à jour qui modifie `infrastructure/database/init/` (par exemple l'ajout du compte de migration), recréer le volume : `scripts/dev-reset.sh`.
- Les erreurs suivent le format Problem Details du contrat public (`code`, `correlation_id`), sans détail technique.

## Mettre à jour une dépendance

- Java : version dans `pom.xml` (gérée par Spring Boot autant que possible).
- Python : modifier `requirements.in` ou `requirements-dev.in`, puis régénérer les fichiers verrouillés avec leurs empreintes SHA-256 (pip-tools 7.6.0, hors du projet) :
  `pip-compile --generate-hashes --allow-unsafe --strip-extras --no-emit-index-url -o requirements.txt requirements.in`, puis la même commande pour `requirements-dev.txt` / `requirements-dev.in`.
  L'installation (`--require-hashes`) refuse tout paquet dont l'empreinte diffère.
- Images : voir `infrastructure/docker/README.md`.
- Chaque ajout suit la vérification de licence de `CONTRIBUTING.md` / `THIRD_PARTY_NOTICES.md`.
