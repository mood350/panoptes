# ADR-010 — Journal d'audit

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Les actions sensibles doivent être tracées, résistantes à l'altération et exportables (cahier §3.12, AT-07).

## Problème
Comment garantir qu'une action sensible ne peut pas avoir lieu sans trace fiable ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Logs techniques | Déjà là | Altérables, mélangés, souvent purgés |
| **Table d'audit en ajout seul, même transaction** | Atomique, isolée par tenant | Altérable par un administrateur de base |
| Ancrage externe (horodatage tiers, stockage WORM) | Preuve forte | Composant ou service de plus |

## Recommandation
- Journal métier distinct des logs : acteur, action, objet, horodatage, tenant, contexte, résultat, identifiant de corrélation.
- Ajout seul : le rôle applicatif ne peut ni modifier ni supprimer.
- Écrit dans la même transaction que l'action ; si l'audit échoue, l'action échoue. Les consultations sensibles sont auditées avant de rendre le contenu.
- Pas de copie du contenu confidentiel.
- Détection d'altération par empreintes chaînées ou scellements périodiques, choisie dans PAN-022.

## Avantages
Aucune action sensible sans trace.

## Limites
Sans ancrage externe, un administrateur de base peut altérer le journal sans que ce soit prouvable.

## Conséquences
Conservation et suppression : Q-13.
