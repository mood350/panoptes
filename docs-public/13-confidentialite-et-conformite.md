# Confidentialité et conformité

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**. Ce document n'est pas un avis juridique.

## Répartition des responsabilités

| Sujet | PANOPTES | Votre établissement |
|---|---|---|
| Capacités techniques : traçabilité, isolation, journal d'audit, explication des alertes | Fournit | Vérifie |
| Règles, seuils, scénarios, habilitations, durées de conservation | Permet de configurer | Décide, avec ses experts |
| Obligations réglementaires (déclarations, délais, conservation légale) | Ne les assume pas | En reste responsable |

PANOPTES aide à repérer des éléments à examiner. Il ne qualifie pas une opération de frauduleuse ni de blanchiment, et ne transmet rien à une autorité.

## Données personnelles

- Vous envoyez des [références opaques](07-modele-des-transactions.md#références-opaques) ; vous conservez la clé de réidentification.
- Évitez les champs libres contenant des données personnelles (`payment_reference`).
- Les données de chaque établissement sont isolées.
- Les données d'un établissement ne sont pas utilisées pour entraîner des modèles destinés à un autre établissement, sauf autorisation explicite de sa part et cadre contractuel approprié.

## Confidentialité de la surveillance AML

Les informations AML ne sont pas exposées par l'API d'intégration ni par les webhooks, pour éviter qu'un système tiers ne révèle une surveillance à la personne concernée.

## Références réglementaires

Aucune obligation réglementaire n'est décrite dans cette documentation préliminaire. Toute référence future indiquera l'autorité, le texte, sa date, la source et la date de vérification, ou portera la mention « à valider par un professionnel ».

## Questions en suspens

Hébergement et localisation des données, durées de conservation et procédures de suppression : non encore définis.
