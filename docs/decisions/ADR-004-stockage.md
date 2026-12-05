# ADR-004 — Stockage, migrations, montants et temps

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Les données financières exigent exactitude, traçabilité et reproductibilité.

## Problème
Quel stockage, quelles migrations, et quelles représentations pour les montants et les dates ?

## Options
| Sujet | Options | Recommandation |
|---|---|---|
| Base | PostgreSQL seul / + base documentaire / + base analytique | PostgreSQL seul, aucun besoin démontré pour une autre base |
| Migrations | Flyway / Liquibase | Flyway (SQL natif, adapté aux politiques RLS), à approuver |
| Montants | `double` / entier en unités mineures / décimal exact | Décimal exact (`numeric` en base, `BigDecimal` en Java, chaîne dans les contrats) |
| Dates | Heure locale / UTC | Instants UTC (`timestamptz`) ; fuseau source conservé à part |
| Tests | Base en mémoire / vrai PostgreSQL jetable | Testcontainers avec PostgreSQL |

L'entier en unités mineures est écarté : le nombre de décimales varie selon la devise, et certains taux de change exigent plus de précision.

## Recommandation
Tableau ci-dessus. Migrations en avant seulement, relues par un humain ; une migration appliquée n'est jamais modifiée. Seule l'API Java accède à la base.

## Avantages
Aucune erreur d'arrondi binaire. Un seul moteur à exploiter.

## Limites
Les requêtes analytiques lourdes peuvent gêner l'ingestion. Partitionnement et réplicas sont à réexaminer avec des mesures (PAN-041).

## Conséquences
Précision maximale des montants : Q-05. Chiffrement au repos selon l'hébergement : Q-07.
