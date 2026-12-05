# ADR-009 — Séparation fraude / AML

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Fraude et AML ont des objectifs, des labels, des seuils et des règles de confidentialité différents (cahier §3.7, §10.2).

## Problème
Comment partager les données et le moteur sans mélanger les conclusions ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Moteur unique avec étiquette de domaine | Moins de code | Mélanges et fuites d'informations AML trop faciles |
| Deux moteurs complets | Séparation totale | Duplication sans bénéfice |
| **Socle partagé, évaluations séparées** | Réutilisation sans mélange | Discipline de frontière |

## Recommandation
- Modules `fraud` et `aml` sans dépendance mutuelle.
- Séparés : règles, paramètres, signaux, scores, labels, alertes, dossiers, permissions.
- Partagés : transactions, référentiel, caractéristiques génériques, moteur d'exécution des règles, contrat de signal.
- Un signal statistique « transversal » est un fait ; chaque domaine l'interprète séparément.
- Aucun score fusionné. Une alerte appartient à un seul domaine (H-09).

## Avantages
Confidentialité AML préservée ; validation des modèles par domaine.

## Limites
Un même fait peut produire deux alertes, une par domaine.

## Conséquences
Test de frontières dédié. Permissions distinctes dans [04](../04-securite.md#5-rôles-et-permissions).
