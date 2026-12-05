# ADR-008 — Identité : Keycloak, OIDC, OAuth 2.0 et JWT

**Statut : PROPOSÉ** · 2026-12-05 · oriente Q-11 vers Keycloak, sans la clore (C-16)

## Contexte
Humains (analystes, administrateurs) et machines (systèmes des établissements) doivent s'authentifier. PANOPTES ne doit pas coder sa propre gestion de mots de passe.

Rôle de chaque standard :
- **OIDC** (OpenID Connect) : authentifier une personne.
- **OAuth 2.0** : déléguer une autorisation et authentifier une machine.
- **JWT** (JSON Web Token) : format possible du jeton d'accès.

Ce sont trois couches complémentaires, pas des options concurrentes.

## Problème
Quel fournisseur d'identité, quels flux, et où vivent les autorisations ?

## Options
| Option | Pour | Contre |
|---|---|---|
| **Keycloak auto-hébergé** | Standard, MFA, local et production identiques, pas de licence | Composant à exploiter et à mettre à jour souvent |
| Service d'identité managé | Exploitation déléguée | Dépend de l'hébergement, de la résidence des données et du coût (Q-07) |
| Gestion maison | — | Rejeté |

## Recommandation
Détails : [04-securite](../04-securite.md).
- Keycloak est le fournisseur d'identité, caché derrière des URL propres à PANOPTES (Q-22).
- Humains : Authorization Code + PKCE, via le BFF ([ADR-013](ADR-013-bff-navigateur.md)).
- Machines : Client Credentials, un client par système source et par tenant, permissions limitées (Q-26).
- API Java : Spring Security Resource Server ; validation de la signature (JWKS), de `iss`, `aud`, `exp` et `nbf`.
- **Les autorisations effectives viennent de PANOPTES, pas du jeton** : un claim `tenant_id` ne suffit jamais. L'API vérifie l'appartenance au tenant et les permissions en base.
- MFA portée par Keycloak (Q-23).

## Avantages
Standards ouverts ; le fournisseur peut être remplacé sans toucher aux clients.

## Limites
Keycloak publie des versions fréquentes, et chaque branche mineure cesse d'être maintenue à la sortie de la suivante : plan de mise à jour nécessaire. Sa haute disponibilité est à concevoir.

## Conséquences
`identity` et `integrations` appellent l'API d'administration de Keycloak avec un compte de service aux droits restreints.

## Questions ouvertes
Q-11, Q-21, Q-22, Q-23, Q-26.
