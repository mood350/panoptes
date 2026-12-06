# Guide administrateur

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**.

## Rôles

| Rôle | Peut |
|---|---|
| Responsable de l'établissement | Nommer les administrateurs |
| Administrateur | Gérer utilisateurs, paramètres et intégrations ; n'accède pas aux dossiers AML |
| Analyste fraude | Instruire les alertes fraude |
| Analyste AML | Instruire les alertes AML |
| Responsable conformité | Superviser l'AML, approuver les règles AML |
| Auditeur | Consulter sans modifier, pour une durée limitée |

La supervision d'une équipe s'attribue séparément, par domaine. L'auteur d'une règle ne peut pas l'approuver.

## Gérer les utilisateurs

1. Invitez l'utilisateur par son adresse professionnelle.
2. Attribuez un rôle, le plus restreint possible.
3. Retirez l'accès dès le départ d'une personne. Le retrait est pris en compte lors des vérifications d'accès ; le traitement des sessions et jetons déjà ouverts, et ses délais, seront précisés.

## Gérer les intégrations

Voir [Guide d'intégration](05-guide-integration.md), étapes 3 à 5. Chaque intégration correspond à un seul de vos systèmes sources.

## Suivre la qualité des données

Consultez les messages en quarantaine : motif, champ concerné, date. Corrigez à la source, puis renvoyez.

## Captures à produire

Liste des utilisateurs ; attribution d'un rôle ; création d'une intégration ; quarantaine.
