# ADR-001 — Monorepo et organisation du dépôt

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Trois applications (API Java, service Python, console web) partagent des contrats. Selon `AGENTS.md`, chaque contrat évolue avec ses tests et sa documentation.

## Problème
Comment garder contrats, code, tests et documentation synchronisés avec un minimum d'outillage ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Un dépôt par application | Droits séparés | Contrats désynchronisés, PR multiples |
| **Monorepo, outils natifs** | Changement atomique, un seul historique | CI à filtrer par chemin |
| Monorepo avec outil dédié (Nx, Bazel…) | Builds incrémentaux | Outil de plus sans besoin démontré |

## Recommandation
Monorepo, chaque application avec son outil natif :

```text
README.md  AGENTS.md  CONTRIBUTING.md  SECURITY.md
docs/            documentation interne (voir docs/README.md)
docs-public/     sources de la documentation externe, séparées
contracts/       openapi/public, openapi/internal, events, examples
apps/web/        console React
services/api/    Spring Boot
services/intelligence/   Python
datasets/        synthetic/, manifests/
infra/           docker/, local/
scripts/
.github/
```

Un dossier n'est créé que lorsqu'il a un contenu réel. Les documents sources (cahier des charges, workflow) restent à la racine jusqu'à PAN-001, puis vont dans `docs/sources/`, figés.

Branches : `main` protégée, `feature/`, `fix/`, `docs/` suivis de l'identifiant du ticket.

## Avantages
Un seul endroit, une seule PR pour un changement de contrat.

## Limites
Droits d'accès identiques sur tout le dépôt. La CI devra filtrer par chemin si elle devient lente.

## Conséquences
`docs/` et `docs-public/` ne se mélangent pas ([ADR-016](ADR-016-documentation-et-portail.md)).

## Questions ouvertes
H-08 (hébergement GitHub), Q-12 (outils sous Windows).
