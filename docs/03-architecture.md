# 03 — Architecture

Statut : PROPOSÉ · 2026-12-05. Décisions détaillées : [decisions/](decisions/README.md). Versions : [ADR-018](decisions/ADR-018-socle-technologique.md).

## 1. Vue d'ensemble

Monolithe modulaire Spring Boot ([ADR-002](decisions/ADR-002-monolithe-modulaire.md)), service Python de calcul sans base de données ([ADR-006](decisions/ADR-006-contrat-java-python.md)), console React/TypeScript servie derrière un BFF ([ADR-013](decisions/ADR-013-bff-navigateur.md)), PostgreSQL ([ADR-004](decisions/ADR-004-stockage.md)), Keycloak comme fournisseur d'identité ([ADR-008](decisions/ADR-008-identite-keycloak-oidc.md)).

```mermaid
flowchart LR
  SRC[Systèmes de l'établissement] -->|HTTPS, Bearer, Client Credentials| V1
  U[Utilisateurs habilités] --> WEB[Console React/TS]
  WEB -->|cookie de session| BFF
  subgraph API[Application Spring Boot]
    BFF[Chaîne /bff/** : client OAuth, session]
    V1[Chaîne /v1/** : resource server, sans session]
    MOD[Modules métier]
    JOBS[Travailleurs : file outbox]
  end
  BFF --> MOD
  V1 --> MOD
  MOD --> DB[(PostgreSQL 18, RLS)]
  JOBS --> DB
  JOBS -->|HTTP interne authentifié| PY[Intelligence Python / FastAPI]
  BFF -->|Authorization Code + PKCE| KC[Keycloak]
  SRC -->|jeton| KC
  JOBS -->|webhooks signés| SRC
```

Frontières de confiance :
1. systèmes sources → API publique : entrée non fiable ;
2. navigateur → BFF ;
3. API → base : rôle applicatif restreint ;
4. API → Python : réseau interne, appel authentifié, données minimisées ;
5. tenant ↔ tenant ;
6. PANOPTES → destinations de webhooks : URL fournie par le client, non fiable.

## 2. Technologies

| Technologie | MVP | Justification ou déclencheur |
|---|---|---|
| Java 25, Spring Boot 4.2.x, Spring Security | Oui | `AGENTS.md` ; support long ([ADR-018](decisions/ADR-018-socle-technologique.md)) |
| PostgreSQL 18 | Oui | Source de vérité, RLS, file de tâches |
| Python 3.14, FastAPI | Oui | Calcul statistique ; contrat OpenAPI |
| React 19, TypeScript 6, Vite | Oui | `AGENTS.md` |
| Keycloak 26.x | Oui | OIDC/OAuth 2.0 standard, MFA, auto-hébergeable |
| Docker / Compose | Oui | Environnement local reproductible |
| GitHub Actions | Oui | H-08 |
| JUnit 6 + Testcontainers, Pytest, Vitest + Playwright | Oui | Tests à chaque niveau ([08](08-tests-et-qualite.md)) |
| Kafka | **REPORTÉ** | Débit ou rejeu mesuré au-delà de la file PostgreSQL ([ADR-005](decisions/ADR-005-traitement-asynchrone.md)) |
| Redis | **REPORTÉ** | Besoin de cache ou de limitation de débit mesuré ; sessions en PostgreSQL d'abord (Q-19) |
| Neo4j | **REPORTÉ** | Analyse de graphes au-delà d'un prototype en SQL ([06 §6](06-intelligence-artificielle.md#6-graphes)) |
| Kubernetes | **REPORTÉ** | Cible d'hébergement choisie (Q-07) et besoin d'orchestration démontré |
| Microservices supplémentaires | **REPORTÉ** | Module à cycle de déploiement ou charge distincts, démontrés |

## 3. Responsabilités Java et Python

| Sujet | Java (API) | Python (intelligence) |
|---|---|---|
| Authentification, autorisation, tenant | Responsable unique | Vérifie seulement l'appelant interne |
| Base de données | Seul accès | **Aucun** |
| Ingestion, idempotence, quarantaine | Oui | Non |
| Règles déterministes et agrégats | Oui | Non |
| Statistiques | Choisit les données, appelle, persiste | Vérifie l'admissibilité, calcule, renvoie limites et avertissements |
| ML (plus tard) | Choisit la version approuvée, persiste | Inférence ; entraînement hors ligne, processus séparé |
| Alertes, dossiers, décisions, audit métier | Oui | Jamais |
| Reproductibilité | Conserve les entrées et les versions | Renvoie version de méthode, paramètres, versions de bibliothèques, graine |

## 4. Modules

Seize domaines fonctionnels demandés, quinze modules Java + le service Python. Un module n'est créé que lorsqu'il a un contenu (C-19).

| Domaine fonctionnel | Module | Statut | Remarque |
|---|---|---|---|
| Identity & Access Management | `identity` | PROPOSÉ | Utilisateurs, appartenances, permissions ; Keycloak authentifie |
| Tenant Management | `tenancy` | PROPOSÉ | Tenant, cycle de vie, contexte tenant |
| Customer Management | `parties` | PROPOSÉ | Fusionné avec les comptes : mêmes références opaques, même cycle de vie |
| Account Management | `parties` | PROPOSÉ | Voir ligne précédente |
| Transaction Ingestion | `ingestion` | PROPOSÉ | Idempotence, quarantaine, imports |
| Transaction Management | `transactions` | PROPOSÉ | Transaction, jambes, versions |
| Fraud Detection | `fraud` | PROPOSÉ | Ne dépend jamais de `aml` |
| AML Monitoring | `aml` | PROPOSÉ | Ne dépend jamais de `fraud` |
| Statistical Analysis | `analytics` (Java) + `intelligence` (Python) | PROPOSÉ | Passerelle Java, calcul Python |
| Risk Intelligence | — | PROPOSÉ | Nom d'ensemble pour `features`, `rules`, `analytics`, `fraud`, `aml` ; pas de module propre |
| Alert Management | `alerts` | PROPOSÉ | Consomme le contrat de signal |
| Case Management | `cases` | PROPOSÉ | Dossiers, notes, pièces, décisions |
| Compliance Reporting | `reporting` | REPORTÉ | Q-09 |
| Audit & Governance | `audit` | PROPOSÉ | Ajout seul ([ADR-010](decisions/ADR-010-audit.md)) |
| Model Management | `models` | REPORTÉ | Avant tout ML |
| Integration Management | `integrations` | PROPOSÉ | Clients OAuth via l'API d'administration Keycloak, webhooks |

Modules techniques : `jobs` (file outbox), `features` (agrégats versionnés), `rules` (règles déclaratives).

Règles de frontière :
- un module n'accède qu'à ses tables ; les autres passent par son interface publique ;
- aucune dépendance cyclique (test d'architecture) ;
- `fraud` et `aml` ne se connaissent pas ([ADR-009](decisions/ADR-009-separation-fraude-aml.md)) ;
- `fraud`, `aml` et `analytics` publient au contrat de signal ; `alerts` ne les appelle pas.

## 5. Structure du dépôt

Cible ([ADR-001](decisions/ADR-001-monorepo.md)). Un dossier n'est créé que lorsqu'il a un contenu réel.

```text
panoptes/
├── AGENTS.md  README.md
├── docs/                  # interne : 01..10, decisions/, backlog/, glossary.md
├── docs-public/           # externe : brouillons non publiés
├── contracts/
│   ├── openapi/public/    # API publique (PROPOSÉ)
│   ├── openapi/internal/  # contrat Java ↔ Python (PAN-007)
│   └── examples/          # exemples synthétiques
├── apps/web/              # React + TypeScript (PAN-008)
├── services/api/          # Spring Boot (PAN-006)
├── services/intelligence/ # Python (PAN-007)
├── datasets/synthetic/    # PAN-011
├── infra/local/           # Compose (PAN-009)
└── .github/workflows/     # CI (PAN-010)
```

## 6. Déclencheurs de réexamen

Réouvrir [ADR-002](decisions/ADR-002-monolithe-modulaire.md) ou [ADR-005](decisions/ADR-005-traitement-asynchrone.md) seulement sur mesure (PAN-041) : file en retard durable, contention PostgreSQL, besoin de déploiement séparé d'un module.
