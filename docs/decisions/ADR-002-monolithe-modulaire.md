# ADR-002 — Monolithe modulaire et frontières

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
`AGENTS.md` et le cahier §5 demandent une architecture modulaire sans microservices prématurés.

## Problème
Comment séparer les domaines métier sans coût de système distribué ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Microservices | Déploiement indépendant | Transactions distribuées, exploitation lourde, sans besoin démontré |
| Couches techniques (controller / service / repository) | Connu | Frontières métier invisibles |
| **Monolithe modulaire** | Cohérence transactionnelle simple, frontières explicites | Discipline à faire respecter par un test |
| Modules de build séparés | Frontières vérifiées à la compilation | Coût initial plus élevé |

## Recommandation
- Un seul déployable Spring Boot, découpé selon [03-architecture §4](../03-architecture.md#4-modules).
- Un paquet par module : interface publique d'un côté, implémentation interne de l'autre.
- Chaque module possède ses tables : aucune jointure ni écriture dans les tables d'un autre module.
- Frontières vérifiées par un test en CI. Outil à approuver : Spring Modulith ou ArchUnit.
- Le service Python est le seul autre service ([ADR-006](ADR-006-contrat-java-python.md)).

## Avantages
Une transaction de base couvre ingestion, journal et tâche à traiter. Démarrage local simple.

## Limites
Une panne de l'API arrête tout. Montée en charge par réplication de l'ensemble.

## Conséquences
Extraire un module en service reste possible si une contrainte mesurée l'impose : volume, isolation réglementaire, cycle de livraison distinct.
