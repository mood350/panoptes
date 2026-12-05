# ADR-005 — Traitement asynchrone sans broker

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
La détection doit survivre aux pannes et pouvoir être rejouée. Kafka et Redis ne sont pas justifiés au MVP (`AGENTS.md`).

## Problème
Comment enchaîner ingestion, calcul et détection de façon fiable sans nouveau composant ?

## Options
| Option | Pour | Contre |
|---|---|---|
| **File de tâches dans PostgreSQL (« outbox »)** | Même transaction que la donnée, aucun composant ajouté | Débit borné par la base |
| Kafka | Débit, rejeu, découplage | Exploitation lourde, besoin non mesuré |
| Événements en mémoire | Simple | Perte en cas de panne |

## Recommandation
- La tâche est écrite dans la même transaction que la donnée.
- Prise concurrente par verrouillage de lignes (`FOR UPDATE SKIP LOCKED`), tentatives bornées, échec définitif visible et rejouable.
- Livraison au moins une fois : chaque consommateur est idempotent.
- Pas d'ordre global garanti ; les fenêtres temporelles reposent sur `occurred_at`.
- Le répartiteur ne lit que des identifiants ; le traitement s'exécute sous le contexte du tenant ([ADR-003](ADR-003-isolation-tenant.md)).

## Avantages
Rejeu contrôlé et traçable ; un composant de moins.

## Limites
Pas de diffusion à de multiples consommateurs externes.

## Conséquences
Déclencheurs de réexamen : retard de file ou débit hors des cibles mesurées (Q-08, PAN-041), ou besoin de diffuser des événements à plusieurs systèmes.
