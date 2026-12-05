# Authentification et sécurité

> **BROUILLON — non publiable.** Fondé sur des propositions non validées. Statut : **PLANIFIÉ**. Les adresses en `.example` sont fictives.

## Obtenir un jeton (OAuth 2.0 Client Credentials)

```http
POST /oauth2/token HTTP/1.1
Host: auth.sandbox.panoptes.example
Content-Type: application/x-www-form-urlencoded
Authorization: Basic <identifiant:secret encodés en base64>

grant_type=client_credentials&scope=transactions:write
```

Réponse : `access_token`, `token_type` (`Bearer`), `expires_in` (en secondes). Réutilisez le jeton jusqu'à son expiration ; n'en demandez pas un par requête.

Utilisation :

```http
POST /v1/transactions HTTP/1.1
Host: api.sandbox.panoptes.example
Authorization: Bearer <access_token>
```

## Scopes

| Scope | Permet |
|---|---|
| `transactions:write` | Envoyer des transactions |
| `transactions:read` | Relire les transactions de votre établissement |
| `fraud_assessments:read` | Lire les résultats d'analyse fraude, si votre administrateur l'autorise |

Demandez uniquement les scopes nécessaires. Aucun résultat AML n'est accessible par l'API.

## Méthodes d'authentification du client

| Environnement | Méthode prévue |
|---|---|
| Sandbox | Identifiant et secret client |
| Production | Clé privée (assertion signée `private_key_jwt`) — à confirmer |

## Bonnes pratiques

- Stockez secrets et clés dans un coffre ; jamais dans le code ni les journaux.
- Faites tourner les secrets régulièrement : la console permet d'avoir deux secrets actifs pendant la transition.
- Révoquez immédiatement un secret exposé.
- Appelez l'API uniquement en HTTPS.
- Votre établissement est déterminé par votre intégration ; vous n'avez jamais à l'indiquer dans la requête.

## Connexion à la console

Les utilisateurs se connectent par la console avec vérification en deux étapes. Aucun jeton n'est conservé par le navigateur.
