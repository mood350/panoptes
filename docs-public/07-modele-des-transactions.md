# Modèle des transactions

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées (version de contrat `1.0` proposée). Statut : **PLANIFIÉ**. Les exemples sont **illustratifs**, avec des données fictives, et n'ont pas été testés contre PANOPTES.

## Une transaction, des jambes

Une **transaction** est une opération. Elle contient une ou plusieurs **jambes** : chacune est un mouvement sur un compte.

- `DEBIT` : l'argent sort de ce compte.
- `CREDIT` : l'argent entre sur ce compte.
- `INTERNAL` : compte tenu par votre établissement. `EXTERNAL` : compte dans un autre établissement.

Envoyez les jambes que vous connaissez. Un dépôt d'espèces n'a qu'une jambe `CREDIT`. Débits et crédits n'ont pas à s'équilibrer.

## Champs

O = obligatoire, C = conditionnel, F = facultatif. Les listes de valeurs (`transaction_type`, `channel`, `status`, `relation_type`, `leg_type`) sont **proposées** et restent à valider avec des experts métier.

| Champ | O/C/F | Description |
|---|---|---|
| `schema_version` | O | `"1.0"` |
| `source_transaction_id` | O | Votre identifiant stable de l'opération |
| `transaction_type` | O | `TRANSFER`, `PAYMENT`, `CASH_DEPOSIT`, `CASH_WITHDRAWAL`, `FEE`, `REFUND`, `REVERSAL` |
| `channel` | O | `MOBILE_APP`, `WEB`, `BRANCH`, `AGENT`, `ATM`, `USSD`, `POS`, `API`, `OTHER` |
| `status` | O | `PENDING`, `BOOKED`, `FAILED`, `CANCELLED`, `REVERSED` |
| `occurred_at` | O | Date avec décalage horaire |
| `legs` | O | 1 à 20 jambes |
| `related_transactions` | C | Obligatoire pour `REFUND` et `REVERSAL` ; 10 au maximum. Chaque lien : `source_transaction_id` et `relation_type` (`REFUND_OF`, `REVERSAL_OF`, `CORRECTION_OF`, `CHARGEBACK_OF`) |
| `fx` | C | Obligatoire si les montants principaux sont dans des devises différentes : `from_currency`, `to_currency`, `rate` (chaîne décimale), `rate_source`, `rate_at` |
| `source_transaction_type`, `source_channel`, `source_status` | F | Vos valeurs d'origine, utiles pour expliquer une alerte |
| `source_event_id` | F | Identifiant de l'événement dans votre système |
| `source_timezone` | F | Fuseau horaire IANA de la source (`Europe/Paris`) |
| `initiation_country` | F | Pays d'initiation, ISO 3166-1 alpha-2 (`FR`) |
| `payment_rail` | F | Réseau ou système de paiement ; nomenclature à définir |
| `payment_reference` | F | Texte libre, 140 caractères au plus ; à omettre s'il peut contenir des données personnelles |

Jambe : `side` (O), `account_scope` (O), `amount` (O), `account_ref` (C : obligatoire si `INTERNAL`), `leg_type` (F : `PRINCIPAL`, `FEE`, `TAX`), `party_ref`, `counterparty_institution_ref`, `country_code` (F).

## Montants et devises

- `amount` = `{ "value": "1250.00", "currency": "EUR" }`.
- `value` est une **chaîne**, positive, avec un point, sans exposant.
- Le nombre de décimales respecte la devise : `"25000"` XOF, `"1250.00"` EUR, `"1250.500"` TND.
- Le sens est donné par `side`, jamais par un signe.

## Références opaques

`account_ref` et `party_ref` sont des références que **vous** produisez à partir de vos identifiants. PANOPTES ne doit recevoir ni nom, ni numéro de téléphone, ni numéro de compte en clair.

Méthodes acceptables :
- **tokenisation** : une table chez vous associe chaque identifiant à un jeton aléatoire ;
- **HMAC** avec une clé secrète conservée chez vous.

Un hachage simple (par exemple SHA-256 d'un numéro de compte) **n'est pas suffisant** : il peut être retrouvé en essayant toutes les valeurs possibles.

La même personne ou le même compte doit toujours recevoir la même référence, sinon les analyses de comportement ne fonctionnent pas.

## Exemples

Exemples synthétiques complets : transfert Mobile Money en XOF, virement avec frais en EUR, remboursement partiel en USD, dépôt d'espèces en TND, et un exemple invalide avec l'erreur attendue, dans le dossier [contracts/examples](../contracts/examples/README.md) du dépôt.

```json
{
  "schema_version": "1.0",
  "source_transaction_id": "SYN-MFI-DEP-000913",
  "transaction_type": "CASH_DEPOSIT",
  "channel": "BRANCH",
  "status": "BOOKED",
  "occurred_at": "2026-12-01T10:42:10+01:00",
  "legs": [
    { "side": "CREDIT", "account_scope": "INTERNAL", "account_ref": "acc_tok_t7w3e9xb", "amount": { "value": "1250.500", "currency": "TND" } }
  ]
}
```

## Renvoyer et corriger

- Même opération, renvoyée avec la même clé d'idempotence : aucun doublon.
- Opération modifiée (par exemple un statut qui passe de `PENDING` à `BOOKED`) : renvoyez-la avec le même `source_transaction_id` et une **nouvelle** clé ; PANOPTES crée une nouvelle version.
