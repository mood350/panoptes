# ADR-006 — Contrat Java ↔ Python

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Les calculs statistiques et ML relèvent de Python. Les données, l'isolation et les décisions relèvent de Java.

## Problème
Comment faire collaborer les deux sans double propriétaire des données ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Python lit PostgreSQL | Pas de transfert | Deux propriétaires des données, surface de fuite doublée. Rejeté |
| **HTTP interne, contrat OpenAPI** | Simple, testable | Taille des échantillons à surveiller |
| gRPC | Performance | Pas de besoin démontré |
| Calculs en Java | Un seul langage | Écosystème statistique plus pauvre, contredit `AGENTS.md` |

## Recommandation
Contrat détaillé : [07 §3](../07-api-et-integrations-internes.md#3-contrat-java--python).
- HTTP interne, contrat versionné dans `contracts/openapi/internal/`, appelé par les tâches de fond, jamais pendant la réponse d'ingestion.
- Python n'accède jamais à PostgreSQL et ne persiste aucune donnée métier.
- Une requête porte les données d'**un seul tenant**, déjà pseudonymisées.
- Montants en chaînes décimales.
- La réponse comporte méthode, version, paramètres, applicabilité, limites et versions des bibliothèques.
- Appel authentifié (jeton client-credentials d'audience dédiée) sur réseau interne.
- Délai maximal et tentatives bornées ; indisponibilité sans effet sur ingestion et règles (AT-09).

## Avantages
Python remplaçable et testable isolément ; une seule source de vérité.

## Limites
Transfert de données à chaque analyse ; à mesurer avant tout échange par fichier.

## Conséquences
L'entraînement ML, hors ligne, fera l'objet d'un ADR distinct avant tout modèle.
