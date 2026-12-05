# ADR-012 — Stockage des pièces jointes

**Statut : PROPOSÉ, options ouvertes** · 2026-12-05

## Contexte
Les dossiers d'investigation contiennent des pièces dont l'intégrité doit être vérifiable. Le cahier propose un stockage objet chiffré.

## Problème
Où stocker les pièces sans affaiblir l'isolation ni l'audit ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Dans PostgreSQL | Aucun composant, mêmes transaction et RLS | Base et sauvegardes gonflées |
| Stockage objet compatible S3 | Cible du cahier, passage à l'échelle | Nouveau composant ; isolation à reconstruire |
| Système de fichiers | Simple en local | Isolation et déploiement fragiles |

## Recommandation
Interface de stockage interne au module `cases`, implémentation choisie après Q-07 et Q-15. Dans tous les cas : empreinte à l'ajout, autorisation et audit à chaque accès, liste blanche de types, taille bornée, analyse antivirus.

## Avantages
L'implémentation peut changer sans toucher au métier.

## Limites
Décision différée jusqu'à J4.

## Conséquences
PAN-032 reste bloqué tant que cette décision n'est pas prise.
