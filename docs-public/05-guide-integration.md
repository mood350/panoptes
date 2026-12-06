# Guide d'intégration

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**. Les adresses en `.example` sont fictives.

## Parcours en 12 étapes

| # | Étape | Où |
|---|---|---|
| 1 | Lire le [modèle des transactions](07-modele-des-transactions.md) | Documentation |
| 2 | Préparer la correspondance entre vos champs et ceux de PANOPTES (types, canaux, statuts) | Chez vous |
| 3 | Mettre en place la pseudonymisation de vos identifiants ([références opaques](07-modele-des-transactions.md#références-opaques)) | Chez vous |
| 4 | Créer une intégration **sandbox** dans la console | Console, administrateur |
| 5 | Conserver l'identifiant client et le secret (affiché une seule fois) dans votre coffre de secrets | Chez vous |
| 6 | Obtenir un jeton d'accès ([Authentification](06-authentification-et-securite.md)) | API |
| 7 | Envoyer une première transaction avec une clé d'idempotence | `POST /v1/transactions` |
| 8 | Relire la transaction | `GET /v1/transactions/{transaction_id}` |
| 9 | Traiter les erreurs et réessayer correctement ([Erreurs](11-erreurs-et-depannage.md)) | Votre code |
| 10 | Configurer et vérifier les webhooks, si vous les utilisez ([Webhooks](08-webhooks.md)) | Console, votre code |
| 11 | Rejouer vos cas de test, y compris les cas invalides ([Sandbox](10-sandbox-et-tests.md)) | Sandbox |
| 12 | Demander le passage en production ([Production](12-production-et-exploitation.md)) | Console |

## Principes à respecter

- Une clé d'idempotence par opération ; en cas de doute, renvoyez avec **la même** clé.
- Montants en chaînes décimales (`"1250.00"`), jamais en nombres.
- Dates avec décalage horaire (`2026-11-30T09:15:00+01:00`).
- Aucun nom, numéro de téléphone ou numéro de compte en clair.
- L'analyse est asynchrone : la réponse à l'envoi ne contient aucun résultat d'analyse.
