# 07 — API et intégrations internes

Statut : PROPOSÉ · 2026-12-05. **Aucun endpoint n'existe.** Conventions : [ADR-014](decisions/ADR-014-conventions-api-publique.md).

## 1. Surfaces

| Surface | Chemin | Authentification | Public |
|---|---|---|---|
| API publique | `/v1/**` | Bearer, Client Credentials | Systèmes des établissements |
| API de la console | `/bff/**` | Cookie de session (BFF) | Navigateur, non documentée publiquement |
| Contrat interne | réseau interne | Jeton de service | API → Python |

## 2. API publique proposée

Contrat : [panoptes-api-v1.proposed.yaml](../contracts/openapi/public/panoptes-api-v1.proposed.yaml) (OpenAPI 3.1, `1.0.0-proposed`).

| Méthode | Chemin | Scope | Statut |
|---|---|---|---|
| POST | `/v1/transactions` | `transactions:write` | PROPOSÉ |
| GET | `/v1/transactions?source_transaction_id=` | `transactions:read` | PROPOSÉ |
| GET | `/v1/transactions/{transaction_id}` | `transactions:read` | PROPOSÉ |
| GET | `/v1/transactions/{transaction_id}/fraud-assessment` | `fraud_assessments:read` | PROPOSÉ (Q-18) |

Non repris du cahier §7 (C-24) : import batch par API, gestion des webhooks par API, endpoints d'analyse statistique, endpoints AML. Aucun résultat AML n'est exposé aux intégrations machine (Q-18).

### Catalogue d'erreurs

Format Problem Details (RFC 9457), `application/problem+json`. Champs : `type`, `title`, `status`, `code`, `correlation_id` (obligatoires), `detail`, `quarantine_id`, `errors[]` (`pointer`, `code`, `message`). Aucune donnée sensible.

| HTTP | `code` | Cause | Action du client |
|---|---|---|---|
| 400 | `MALFORMED_REQUEST` | JSON illisible, paramètre invalide | Corriger la requête |
| 400 | `IDEMPOTENCY_KEY_MISSING` | En-tête absent sur un POST | Ajouter `Idempotency-Key` |
| 401 | `AUTHENTICATION_REQUIRED` | Jeton absent | Obtenir un jeton |
| 401 | `INVALID_TOKEN` | Jeton expiré, mal signé, mauvaise audience | Renouveler le jeton |
| 403 | `INSUFFICIENT_PERMISSION` | Scope ou permission manquant | Demander la permission à l'administrateur |
| 403 | `TENANT_INACTIVE` | Tenant suspendu | Contacter le support |
| 404 | `NOT_FOUND` | Inexistant ou autre tenant | Vérifier l'identifiant |
| 409 | `IDEMPOTENCY_KEY_REUSED` | Même clé, contenu différent | Nouvelle clé pour une nouvelle opération |
| 409 | `IDEMPOTENCY_REQUEST_IN_PROGRESS` | Requête identique en cours | Réessayer plus tard, même clé |
| 413 | `PAYLOAD_TOO_LARGE` | Corps trop volumineux (limite à fixer) | Réduire |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Pas `application/json` | Corriger l'en-tête |
| 422 | `VALIDATION_FAILED` | Contrat non respecté ; quarantaine | Corriger selon `errors[]` |
| 422 | `UNSUPPORTED_SCHEMA_VERSION` | `schema_version` inconnue | Utiliser une version supportée |
| 422 | `UNSUPPORTED_CURRENCY` | Devise hors liste ISO 4217 | Corriger |
| 422 | `UNSUPPORTED_VALUE` | Valeur de nomenclature inconnue | Corriger le mapping |
| 429 | `RATE_LIMITED` | Limite atteinte (valeurs Q-08) | Attendre `Retry-After` |
| 500 | `INTERNAL_ERROR` | Erreur PANOPTES | Réessayer, même clé ; signaler le `correlation_id` |
| 503 | `SERVICE_UNAVAILABLE` | Indisponibilité temporaire | Réessayer, même clé |

## 3. Contrat Java ↔ Python

Décision : [ADR-006](decisions/ADR-006-contrat-java-python.md). Contrat à écrire par PAN-007 dans `contracts/openapi/internal/`.

| Aspect | Proposition |
|---|---|
| Transport | HTTP interne, JSON, contrat OpenAPI versionné |
| Appelant | Tâches de fond Java uniquement, jamais dans la requête d'ingestion |
| Requête | `tenant_id` (un seul), `method`, `method_version`, `parameters`, `population` (descripteur de segment), `observations` (montants en chaînes décimales, devise, horodatage UTC, références opaques), `reference` éventuelle |
| Réponse | `applicability` (`APPLICABLE`, `NOT_APPLICABLE`, `INSUFFICIENT_DATA`) + motif, métriques observée et de référence, écart, test et p-value si pertinents, `sample_size`, avertissements, versions de méthode et de bibliothèques, graine |
| Sécurité | Jeton de service d'audience dédiée ; réseau interne ; aucune persistance côté Python |
| Résilience | Délai maximal, tentatives bornées ; indisponibilité → `ANALYSIS_DEFERRED`, rejeu ultérieur |
| Tests | Tests de contrat des deux côtés ; valeurs calculées indépendamment |

## 4. Webhooks

Décision : [ADR-015](decisions/ADR-015-webhooks.md) (inclusion MVP soumise à Q-10).

- Événements : `transaction.processed`, `transaction.quarantined`. Aucun événement AML.
- En-têtes : `Panoptes-Webhook-Id`, `Panoptes-Webhook-Timestamp`, `Panoptes-Signature: v1=<hex>`.
- Signature : HMAC-SHA256 de `{id}.{timestamp}.{corps brut}` avec le secret de l'abonnement ; comparaison à temps constant.
- Tolérance d'horodatage proposée : 5 minutes ; déduplication par identifiant.
- Livraison au moins une fois ; reprises à délai croissant, nombre borné (valeurs à fixer) ; échecs visibles dans la console.
- Destinations HTTPS, contrôle SSRF, pas de redirection.
- Contenu minimal : identifiants et statut ; le détail se lit par l'API.

## 5. Événements internes

File outbox dans PostgreSQL ([ADR-005](decisions/ADR-005-traitement-asynchrone.md)) : écriture atomique avec la donnée, prise par `FOR UPDATE SKIP LOCKED`, livraison au moins une fois, consommateurs idempotents, tenant porté par chaque tâche. Types initiaux : analyse de transaction, analyse statistique, livraison de webhook. Kafka REPORTÉ.
