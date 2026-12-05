# ADR-014 — Conventions de l'API publique

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
L'API publique est la principale surface d'intégration. Sa cohérence est un argument produit.

## Problème
Quelles règles communes pour la version, les erreurs, l'idempotence et la pagination ?

## Options et recommandation
| Sujet | Options | Recommandation |
|---|---|---|
| Source de vérité | Code annoté / contrat écrit d'abord | Contrat OpenAPI 3.1 écrit d'abord, dans `contracts/openapi/public/` ; le code est testé contre lui |
| Version | En-tête / chemin | Chemin `/v1` ; changement incompatible = `/v2` ; dépréciation annoncée avec un en-tête `Deprecation` et une date |
| Erreurs | Format maison / Problem Details | **Problem Details (RFC 9457)**, `application/problem+json`, avec les extensions `code`, `correlation_id` et `errors[]` |
| Idempotence | Champ du corps / en-tête | En-tête `Idempotency-Key` obligatoire sur chaque `POST` ; réponse d'origine renvoyée en cas de rejeu |
| Pagination | Numéro de page / curseur | Curseur opaque (`page_size`, `page_token`, `next_page_token`) |
| Identifiants | Séquentiels / opaques | Opaques et non devinables |
| Accès à une autre ressource de tenant | 403 / 404 | 404, pour ne pas révéler l'existence |
| Limites de débit | — | 429 avec `Retry-After` ; valeurs à définir (Q-08) |

Contrat proposé : [panoptes-api-v1.proposed.yaml](../../contracts/openapi/public/panoptes-api-v1.proposed.yaml). Catalogue d'erreurs : [07 §2](../07-api-et-integrations-internes.md#2-api-publique-proposée).

## Avantages
Format d'erreur standard, compris par les bibliothèques ; rejeu sûr côté client.

## Limites
Le stockage des clés d'idempotence a un coût ; leur durée de conservation reste à fixer.

## Conséquences
Les tests de contrat (PAN-012) vérifient chaque code d'erreur documenté.
