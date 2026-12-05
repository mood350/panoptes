# 05 — Données et transactions

Statut : PROPOSÉ · 2026-12-05. Décision : [ADR-007](decisions/ADR-007-modele-transactions.md). Contrat : [panoptes-api-v1.proposed.yaml](../contracts/openapi/public/panoptes-api-v1.proposed.yaml). Nomenclatures à valider (Q-05).

## 1. Principes

- **Transaction + TransactionLeg** : une opération (Transaction) comporte une ou plusieurs jambes (TransactionLeg), chacune étant un mouvement sur un compte.
- Le sens est porté par la jambe, **relatif au compte observé** : `DEBIT` = les fonds sortent de ce compte ; `CREDIT` = ils y entrent. Il n'existe pas de `direction` globale ambiguë (C-10, C-15).
- Montants : chaînes décimales exactes, toujours positives, avec devise ISO 4217 explicite. Jamais de nombre flottant.
- Horodatages : RFC 3339 avec décalage obligatoire à l'entrée ; stockés en UTC ; fuseau source conservé à part.
- L'équilibre débit = crédit **n'est pas exigé** : l'établissement ne voit souvent qu'un côté (dépôt d'espèces, virement sortant).
- Références de clients et de comptes : **opaques**, produites par l'établissement ([04 §6](04-securite.md#6-pseudonymisation-et-données-personnelles)).
- Valeurs brutes de la source conservées (`source_*`) à côté des valeurs normalisées.

## 2. Modèle relationnel

```mermaid
erDiagram
  TENANT ||--o{ SOURCE_SYSTEM : possede
  SOURCE_SYSTEM ||--o{ INGESTION_RECORD : recoit
  TENANT ||--o{ TRANSACTION : possede
  TRANSACTION ||--|{ TRANSACTION_VERSION : versions
  TRANSACTION_VERSION ||--|{ TRANSACTION_LEG : jambes
  TRANSACTION_VERSION ||--o{ TRANSACTION_RELATION : liens
  TRANSACTION_LEG }o--o| ACCOUNT_REF : compte
  TRANSACTION_LEG }o--o| PARTY_REF : partie
  INGESTION_RECORD |o--o| TRANSACTION_VERSION : produit
  INGESTION_RECORD |o--o| QUARANTINE_ITEM : ou
```

| Table | Clé | Contenu principal |
|---|---|---|
| `transaction` | `(tenant_id, transaction_id)` ; unique `(tenant_id, source_system_id, source_transaction_id)` | Identité stable, version courante |
| `transaction_version` | `(tenant_id, transaction_id, version)` | Champs de la transaction ; immuable ; `payload_hash`, `schema_version`, `received_at` |
| `transaction_leg` | `(tenant_id, transaction_id, version, leg_no)` | `side`, `leg_type`, `account_scope`, `account_ref`, `party_ref`, `amount_value NUMERIC`, `currency`, `country_code` |
| `transaction_relation` | `(tenant_id, transaction_id, version, ordinal)` | `relation_type`, `related_source_transaction_id` |
| `ingestion_record` | `(tenant_id, source_system_id, idempotency_key)` | `payload_hash`, résultat, réponse d'origine |
| `quarantine_item` | `(tenant_id, quarantine_id)` | Motifs, pointeurs JSON ; contenu brut chiffré, rétention courte (Q-13) |

Toutes les clés étrangères incluent `tenant_id`. Toutes les tables métier ont la RLS forcée ([04 §4](04-securite.md#4-isolation-multi-tenant)). Aucune migration n'est écrite à ce stade.

## 3. Champs

O = obligatoire, C = conditionnel, F = facultatif.

| Champ | O/C/F | Règle |
|---|---|---|
| `schema_version` | O | `1.0` |
| `source_transaction_id` | O | Identifiant stable dans le système source (H-05) |
| `transaction_type` | O | `TRANSFER`, `PAYMENT`, `CASH_DEPOSIT`, `CASH_WITHDRAWAL`, `FEE`, `REFUND`, `REVERSAL` |
| `channel` | O | Canal d'initiation : `MOBILE_APP`, `WEB`, `BRANCH`, `AGENT`, `ATM`, `USSD`, `POS`, `API`, `OTHER` |
| `status` | O | `PENDING`, `BOOKED`, `FAILED`, `CANCELLED`, `REVERSED` |
| `occurred_at` | O | RFC 3339 avec décalage |
| `legs` | O | 1 à 20 jambes |
| `related_transactions` | C | Obligatoire si `REFUND` ou `REVERSAL` |
| `fx` | C | Obligatoire si les jambes `PRINCIPAL` ont des devises différentes (contrôle serveur) |
| `source_event_id`, `source_transaction_type`, `source_channel`, `source_status` | F | Valeurs brutes, pour l'explication |
| `payment_rail` | F | Rail de paiement, distinct du canal (nomenclature Q-05) |
| `source_timezone` | F | Fuseau IANA |
| `initiation_country` | F | ISO 3166-1 alpha-2 |
| `payment_reference` | F | Texte libre ≤ 140, potentiellement personnel |

Jambe :

| Champ | O/C/F | Règle |
|---|---|---|
| `side` | O | `DEBIT` ou `CREDIT` |
| `account_scope` | O | `INTERNAL` (compte tenu par l'établissement) ou `EXTERNAL` |
| `amount` | O | `{ value, currency }` ; décimales conformes à la devise |
| `account_ref` | C | Obligatoire si `INTERNAL` |
| `leg_type` | F | `PRINCIPAL` (défaut), `FEE`, `TAX` |
| `party_ref`, `counterparty_institution_ref`, `country_code` | F | — |

## 4. Contraintes vérifiées par le serveur (au-delà du schéma)

- Nombre de décimales ≤ exposant mineur de la devise (XOF : 0, EUR : 2, TND : 3), liste ISO 4217 versionnée.
- Au moins une jambe `INTERNAL`.
- Jambes `PRINCIPAL` en devises différentes → `fx` présent et cohérent.
- `occurred_at` dans une fenêtre plausible (bornes à fixer, Q-06).
- Aucune somme de montants de devises différentes sans conversion tracée.

## 5. Exemples synthétiques

Fichiers : [contracts/examples/](../contracts/examples/README.md). Exemple : virement sortant avec frais.

```json
{
  "schema_version": "1.0",
  "source_transaction_id": "SYN-BANK-TRF-20261130-0042",
  "transaction_type": "TRANSFER",
  "channel": "WEB",
  "status": "BOOKED",
  "occurred_at": "2026-11-30T09:15:00+01:00",
  "legs": [
    { "side": "DEBIT", "leg_type": "PRINCIPAL", "account_scope": "INTERNAL", "account_ref": "acc_tok_c81h6t0p", "amount": { "value": "1250.00", "currency": "EUR" } },
    { "side": "DEBIT", "leg_type": "FEE", "account_scope": "INTERNAL", "account_ref": "acc_tok_c81h6t0p", "amount": { "value": "1.50", "currency": "EUR" } },
    { "side": "CREDIT", "leg_type": "PRINCIPAL", "account_scope": "EXTERNAL", "account_ref": "ext_tok_v6y2u9wl", "country_code": "DE", "amount": { "value": "1250.00", "currency": "EUR" } }
  ]
}
```

## 6. Idempotence et rejeu

Portée de la clé : `(tenant_id, source_system, idempotency_key)`. Empreinte (`payload_hash`) calculée sur une forme canonique du JSON (définie par PAN-005).

| Cas | Réponse proposée | Effet |
|---|---|---|
| Même clé, même empreinte | 202, réponse d'origine, `Idempotency-Replayed: true` | Aucun |
| Même clé, empreinte différente | 409 `IDEMPOTENCY_KEY_REUSED` | Aucun ; incident journalisé |
| Même clé, première requête encore en cours | 409 `IDEMPOTENCY_REQUEST_IN_PROGRESS` | Aucun |
| Nouvelle clé, même `source_transaction_id`, contenu différent | 202 `ACCEPTED`, version + 1 | Nouvelle version, réévaluation |
| Nouvelle clé, même `source_transaction_id`, contenu identique | 202 `DUPLICATE` | Aucune version ni alerte |
| Version arrivée dans le désordre | 202 | Conservée ; ordre de l'état courant à définir (Q-06) |

Durée de conservation des clés : à fixer (proposé : au moins 30 jours).

## 7. Quarantaine

Motifs : schéma invalide, version inconnue, devise inconnue, décimales incorrectes, valeur sans correspondance. Réponse 422 avec `quarantine_id`, pointeurs JSON, aucune donnée sensible. Aucune transaction créée. Consultation par `TENANT_ADMIN` ; contenu brut à rétention courte.

## 8. Évolution du contrat

Majeure pour tout changement incompatible, mineure pour un ajout facultatif. Schéma, exemples, tests et documentation changent ensemble. Les données gardent leur `schema_version`.
