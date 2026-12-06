# Découvrir PANOPTES

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**.

## Ce que fait PANOPTES

PANOPTES aide vos équipes fraude et conformité à surveiller vos transactions :
1. vos systèmes envoient les transactions à PANOPTES ;
2. PANOPTES applique les règles que **vous** configurez et des analyses statistiques ;
3. il crée des **alertes à examiner**, avec leurs motifs ;
4. vos analystes instruisent les alertes et documentent leurs décisions ;
5. chaque action est tracée.

## Ce que PANOPTES ne fait pas

- Il ne bloque aucune transaction.
- Il ne déclare rien à une autorité.
- Il ne conclut jamais qu'une personne a commis une fraude ou blanchi des fonds : une alerte est un élément à examiner.
- Il ne fournit pas de règles réglementaires toutes faites : vos experts définissent vos règles.

## Fraude et AML, séparés

Les alertes fraude et les alertes AML (lutte contre le blanchiment) sont traitées séparément, par des équipes et avec des permissions différentes.

## Vos données

Vous envoyez des **références opaques** à la place de vos identifiants clients et comptes ([détails](07-modele-des-transactions.md#références-opaques)). Les données de chaque établissement sont isolées de celles des autres.

## Fonctions prévues

| Fonction | Statut |
|---|---|
| Envoi de transactions par API | PLANIFIÉ |
| Import de fichiers | PLANIFIÉ |
| Règles configurables et simulation | PLANIFIÉ |
| Alertes, dossiers, décisions | PLANIFIÉ |
| Analyses statistiques | PLANIFIÉ (expérimental) |
| Webhooks | PLANIFIÉ (sous réserve) |
| Sandbox | PLANIFIÉ |
