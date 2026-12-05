# ADR-015 — Webhooks sortants signés

**Statut : PROPOSÉ** · 2026-12-05 · inclusion au MVP soumise à Q-10

## Contexte
Les intégrateurs doivent savoir quand une transaction est traitée ou mise en quarantaine sans interroger l'API en boucle.

## Problème
Comment prouver l'origine d'une notification, empêcher son rejeu et garantir sa livraison ?

## Options
| Sujet | Options | Recommandation |
|---|---|---|
| Authenticité | Jeton statique / mTLS / signature | Signature HMAC-SHA256 avec horodatage |
| Rejeu | Aucun contrôle / horodatage + identifiant | Horodatage signé et identifiant unique de livraison |
| Livraison | Une tentative / reprises | Au moins une fois, reprises à délai croissant, nombre borné |
| Contenu | Données complètes / minimales | Minimales : identifiants et statut ; le détail se lit par l'API |

## Recommandation
- En-têtes : `Panoptes-Webhook-Id`, `Panoptes-Webhook-Timestamp` (secondes Unix), `Panoptes-Signature: v1=<hex>`.
- Contenu signé : `{id}.{timestamp}.{corps brut}`, HMAC-SHA256 avec le secret de l'abonnement.
- Le destinataire rejette un horodatage hors d'une fenêtre de tolérance (proposition : 5 minutes) et déduplique par `Panoptes-Webhook-Id`.
- Rotation : pendant un chevauchement, deux signatures `v1=` sont envoyées.
- URL de destination en HTTPS uniquement, validée contre l'accès au réseau interne (SSRF).
- Événements proposés : `transaction.processed`, `transaction.quarantined`. **Aucun événement AML.**
- Abonnements gérés dans la console au MVP ; une API de gestion viendra plus tard.

## Avantages
Vérification simple dans tout langage ; aucun contenu sensible transmis.

## Limites
Secret partagé : sa fuite permet de forger des notifications jusqu'à la rotation.

## Conséquences
PAN-043. Guide public [08-webhooks](../../docs-public/08-webhooks.md).
