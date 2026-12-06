# Sandbox et tests

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**.

## La sandbox

Un environnement séparé de la production, pour tester votre intégration :
- adresses distinctes (`api.sandbox.panoptes.example` dans cette documentation, fictive) ;
- intégrations, secrets et utilisateurs distincts de la production ;
- **données synthétiques uniquement** : n'y envoyez jamais de données réelles, même pseudonymisées ;
- règles de démonstration, sans valeur de détection réelle.

## Cas à tester avant la production

| Cas | Résultat attendu |
|---|---|
| Transaction valide | 202, `processing_status` = `ACCEPTED` |
| Même requête renvoyée avec la même clé | 202, même réponse, en-tête `Idempotency-Replayed: true` |
| Même clé, contenu différent | 409 `IDEMPOTENCY_KEY_REUSED` |
| Même transaction, nouvelle clé, contenu identique | 202, `DUPLICATE` |
| Statut modifié, nouvelle clé | 202, nouvelle `version` |
| Montant envoyé comme nombre | 422 `VALIDATION_FAILED` |
| Date sans décalage horaire | 422 `VALIDATION_FAILED` |
| Remboursement sans `related_transactions` | 422 `VALIDATION_FAILED` |
| Jeton expiré | 401 `INVALID_TOKEN` |
| Scope manquant | 403 `INSUFFICIENT_PERMISSION` |
| Identifiant inexistant | 404 `NOT_FOUND` |
| Limite de débit | 429, puis nouvel essai après `Retry-After` |
| Webhook avec signature modifiée | Rejeté par votre code |

## Données de test

Utilisez des références visiblement fictives (`acc_tok_…`, `SYN-…`). Les exemples de la [référence de l'API](reference-api.md) sont synthétiques.
