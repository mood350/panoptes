# ADR-011 — Définition et exécution des règles

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Des administrateurs habilités créent, testent, approuvent, activent et retirent des règles (cahier §3.6).

## Problème
Comment rendre les règles configurables sans permettre l'exécution de code arbitraire ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Règles codées en Java | Typées | Non configurables |
| Langage d'expression ou script | Très expressif | Risque d'exécution de code, difficile à expliquer |
| Moteur tiers (ex. Drools) | Riche | Dépendance majeure à justifier |
| **Format déclaratif validé par schéma** | Sûr, explicable, versionnable | Expressivité limitée au catalogue |

## Recommandation
Détails : [06 §2](../06-intelligence-artificielle.md#2-moteur-de-règles).
- Règle en données structurées : conditions simples et composées sur un catalogue fermé de caractéristiques et d'opérateurs.
- Version immuable après approbation ; cycle brouillon → approuvée → active → suspendue → retirée ; retour arrière par réactivation.
- Domaine (fraude ou AML) obligatoire. Pour une règle d'origine réglementaire : juridiction, source et période de validité.
- Paramètres et seuils par tenant ; aucune valeur universelle dans le code.
- Simulation sur historique sans aucun effet de production (AT-04).
- Séparation auteur / approbateur, sous réserve de Q-20.

## Avantages
Pas d'injection de code ; chaque déclenchement s'explique.

## Limites
Chaque nouvelle caractéristique exige un changement de code testé.

## Conséquences
Moteur tiers à réétudier si le format déclaratif ne suffit plus.
