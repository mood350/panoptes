# Erreurs et dépannage

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**. Les exemples sont **illustratifs**, avec des données fictives, et n'ont pas été testés contre PANOPTES.

## Format des erreurs

Les erreurs suivent le format « Problem Details » (RFC 9457), type `application/problem+json`.

```json
{
  "type": "https://docs.panoptes.example/errors/validation-failed",
  "title": "La transaction ne respecte pas le contrat",
  "status": 422,
  "code": "VALIDATION_FAILED",
  "correlation_id": "corr-7d1e9a40",
  "quarantine_id": "qtn_8XK2M4P9Q1R7T3V5",
  "errors": [
    { "pointer": "/legs/0/amount/value", "code": "DECIMAL_STRING_REQUIRED", "message": "Le montant doit être une chaîne décimale, par exemple \"1500.50\"." }
  ]
}
```

Utilisez `code` dans votre programme, pas `title`. Communiquez `correlation_id` au support.

## Codes

| HTTP | `code` | Que faire |
|---|---|---|
| 400 | `MALFORMED_REQUEST` | Vérifier que le corps est un JSON valide |
| 400 | `IDEMPOTENCY_KEY_MISSING` | Ajouter l'en-tête `Idempotency-Key` |
| 401 | `AUTHENTICATION_REQUIRED` | Ajouter `Authorization: Bearer …` |
| 401 | `INVALID_TOKEN` | Obtenir un nouveau jeton |
| 403 | `INSUFFICIENT_PERMISSION` | Demander le scope à votre administrateur |
| 403 | `TENANT_INACTIVE` | Contacter le support |
| 404 | `NOT_FOUND` | Vérifier l'identifiant |
| 409 | `IDEMPOTENCY_KEY_REUSED` | Utiliser une nouvelle clé pour une opération différente |
| 409 | `IDEMPOTENCY_REQUEST_IN_PROGRESS` | Réessayer plus tard avec la même clé |
| 413 | `PAYLOAD_TOO_LARGE` | Réduire la requête |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Envoyer `Content-Type: application/json` |
| 422 | `VALIDATION_FAILED` | Corriger les champs listés dans `errors` |
| 422 | `UNSUPPORTED_SCHEMA_VERSION` | Utiliser `"schema_version": "1.0"` |
| 422 | `UNSUPPORTED_CURRENCY` | Utiliser un code ISO 4217 |
| 422 | `UNSUPPORTED_VALUE` | Vérifier votre correspondance de valeurs |
| 429 | `RATE_LIMITED` | Attendre `Retry-After` secondes |
| 500 | `INTERNAL_ERROR` | Réessayer avec la même clé ; contacter le support si persistant |
| 503 | `SERVICE_UNAVAILABLE` | Réessayer avec la même clé, à intervalle croissant |

## Réessayer sans risque

- Réessayez **toujours avec la même clé d'idempotence** après une erreur réseau, un 5xx ou un 429.
- Ne réessayez pas un 4xx (sauf 409 « en cours » et 429) sans corriger la requête.
- Espacez les essais de façon croissante, avec une part aléatoire.

## Problèmes fréquents

| Symptôme | Cause probable |
|---|---|
| 401 alors que le jeton vient d'être obtenu | Jeton de la sandbox utilisé en production, ou l'inverse |
| 422 sur `/legs/0/amount/value` | Montant envoyé comme nombre, ou trop de décimales pour la devise |
| 422 sur `/occurred_at` | Date sans décalage horaire |
| 409 `IDEMPOTENCY_KEY_REUSED` | Clé générée une fois puis réutilisée pour plusieurs opérations |
| Doublons dans vos rapports | Nouvelle clé à chaque essai au lieu de réutiliser la même |
| Signature de webhook toujours invalide | Corps décodé puis réencodé avant le calcul ; utilisez le corps brut |
| 404 sur une transaction que vous venez d'envoyer | Mauvais environnement ou mauvaise intégration |
| 422 citant un champ que vous ne pensiez pas envoyer | Champ absent du contrat (faute de frappe, champ interne) : les champs inconnus sont refusés |
