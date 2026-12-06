# Webhooks

> **DOCUMENTATION PRÉLIMINAIRE.** PANOPTES est en phase de conception : les fonctionnalités et l'API décrites ne sont pas encore disponibles en production. Fondé sur des propositions non validées. Statut : **PLANIFIÉ**, inclusion dans la première version non confirmée. Les exemples sont **illustratifs**, avec des données fictives, et n'ont pas été testés contre PANOPTES.

## Événements

| Événement | Quand |
|---|---|
| `transaction.processed` | L'analyse d'une transaction est terminée |
| `transaction.quarantined` | Un message a été mis en quarantaine |

Le contenu est minimal (identifiants). Lisez le détail par l'API. Aucun événement lié à la surveillance AML n'est envoyé.

```json
{
  "id": "wh_01J8Z3K4M5N6P7Q8",
  "type": "transaction.processed",
  "created_at": "2026-12-05T10:00:00Z",
  "data": { "transaction_id": "txn_5Kq8Wm2Zr7Tn4Xb1", "source_transaction_id": "SYN-BANK-TRF-20261130-0042" }
}
```

## Vérifier la signature

En-têtes reçus :

| En-tête | Contenu |
|---|---|
| `Panoptes-Webhook-Id` | Identifiant unique de l'événement |
| `Panoptes-Webhook-Timestamp` | Heure d'envoi, en secondes Unix |
| `Panoptes-Signature` | `v1=<hex>` ; deux valeurs séparées par une virgule pendant un changement de secret |

Procédure :
1. Lisez le corps **brut**, avant tout décodage JSON.
2. Rejetez si l'horodatage s'écarte de plus de 5 minutes de votre horloge.
3. Calculez HMAC-SHA256 de `{id}.{timestamp}.{corps brut}` avec votre secret de webhook.
4. Comparez en temps constant avec chaque valeur `v1=` ; acceptez si l'une correspond.
5. Ignorez un `Panoptes-Webhook-Id` déjà traité.
6. Répondez `2xx` rapidement ; traitez ensuite.

Vecteur de test synthétique : secret `whsec_test_synthetique_0001`, id `wh_01J8Z3K4M5N6P7Q8`, timestamp `1796464800`, corps = l'exemple ci-dessus **sur une ligne, sans espaces**. Signature attendue :
`v1=a9729a58108fafb5685c3cccfabf445ca4b171a3d10fef169d3f708b18e8e115`

Code de vérification : [Exemples de code](09-exemples-de-code.md#vérifier-un-webhook).

## Livraison

Politique proposée, à confirmer lors de la validation technique :
- Au moins une fois : un même événement peut arriver plusieurs fois.
- L'ordre n'est pas garanti.
- Sans réponse `2xx`, nouvelles tentatives à intervalle croissant, en nombre limité ; les échecs sont visibles dans la console.
- Destinations en HTTPS uniquement ; les redirections ne sont pas suivies.

## Configurer

Dans la console : URL de destination, événements choisis, secret (affiché une seule fois). Le changement de secret prévoit une période où deux signatures sont envoyées.
