# Référence de l'API

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Générée à la main depuis un contrat OpenAPI **proposé** (`1.0.0-proposed`), non validé. Statut de chaque opération : **PLANIFIÉ**. Ne générez pas de client à partir de ce contrat proposé. Les exemples sont **illustratifs**, avec des données fictives, et n'ont pas été testés contre PANOPTES.

Base sandbox : `https://api.sandbox.panoptes.example` (fictive). Authentification : [OAuth 2.0 Client Credentials](06-authentification-et-securite.md).

| Opération | Scope | Statut |
|---|---|---|
| [`POST /v1/transactions`](#post-v1transactions) | `transactions:write` | PLANIFIÉ |
| [`GET /v1/transactions?source_transaction_id=`](#get-v1transactions) | `transactions:read` | PLANIFIÉ |
| [`GET /v1/transactions/{transaction_id}`](#get-v1transactionstransaction_id) | `transactions:read` | PLANIFIÉ |
| [`GET /v1/transactions/{transaction_id}/fraud-assessment`](#get-v1transactionstransaction_idfraud-assessment) | `fraud_assessments:read` | PLANIFIÉ |

## POST /v1/transactions

Soumet une transaction. L'analyse est asynchrone : la réponse ne contient aucun résultat.

En-têtes : `Authorization` (obligatoire), `Idempotency-Key` (obligatoire, 8 à 128 caractères `A-Z a-z 0-9 . _ : -`), `X-Correlation-Id` (facultatif).

Corps : voir [Modèle des transactions](07-modele-des-transactions.md). Champs inconnus refusés : 422 `VALIDATION_FAILED`, avec une erreur qui nomme le champ en cause.

Réponse 202 :

```json
{
  "transaction_id": "txn_5Kq8Wm2Zr7Tn4Xb1",
  "source_transaction_id": "SYN-BANK-TRF-20261130-0042",
  "processing_status": "ACCEPTED",
  "version": 1,
  "received_at": "2026-11-30T08:15:01Z"
}
```

`processing_status` : `ACCEPTED` (nouvelle transaction ou version) ou `DUPLICATE` (contenu identique déjà reçu). En-tête `Idempotency-Replayed: true` si la même clé a déjà été traitée.

Erreurs : 400, 401, 403, 409, 413, 415, 422, 429, 500, 503 ([détail](11-erreurs-et-depannage.md)).

## GET /v1/transactions

Retrouve vos transactions par `source_transaction_id`. Pagination : `page_size` (1 à 100, défaut 20), `page_token` ; la réponse contient `items` et `next_page_token`.

## GET /v1/transactions/{transaction_id}

Dernière version de la transaction, avec `version`, `received_at`, `processed_at` et `processing_status` :
- `ACCEPTED` : reçue, analyse en attente ;
- `PROCESSED` : analyse terminée ;
- `ANALYSIS_DEFERRED` : règles exécutées, une analyse complémentaire est reportée.

Une transaction d'un autre établissement renvoie 404.

## GET /v1/transactions/{transaction_id}/fraud-assessment

Résultat d'analyse **fraude** uniquement, si votre administrateur l'autorise.

```json
{
  "transaction_id": "txn_5Kq8Wm2Zr7Tn4Xb1",
  "status": "COMPLETED",
  "evaluated_at": "2026-11-30T08:15:04Z",
  "transaction_version": 1,
  "alert": { "alert_id": "alr_3Hd9Lp6Qs2Vw8Yz4", "status": "OPEN" },
  "reason_codes": [ { "code": "DEMO_RULE_01", "label": "Règle de démonstration fictive" } ]
}
```

Une alerte est un élément à examiner par vos analystes, pas une conclusion. Aucun score n'est renvoyé. Les codes de motif sont ceux des règles configurées par votre établissement.

## Webhooks

Voir [Webhooks](08-webhooks.md).
