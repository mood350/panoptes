# 04 — Sécurité

Statut : PROPOSÉ · 2026-12-05. Décisions : [ADR-003](decisions/ADR-003-isolation-tenant.md), [ADR-008](decisions/ADR-008-identite-keycloak-oidc.md), [ADR-013](decisions/ADR-013-bff-navigateur.md), [ADR-017](decisions/ADR-017-pseudonymisation.md). Les valeurs chiffrées ci-dessous sont des **propositions** à valider par la sécurité.

## 1. Principes

- Refus par défaut. Toute permission est explicite.
- Le tenant vient de l'identité authentifiée **et** de l'appartenance enregistrée dans PANOPTES. **Un claim `tenant_id` dans un JWT ne suffit jamais.**
- Les permissions effectives sont lues dans la base PANOPTES, pas dans le jeton.
- Défense en couches : application, base (RLS), tests d'accès croisés.
- Aucun secret dans le code, les journaux, les prompts, les fixtures.

## 2. Authentification

| Acteur | Flux | Détail |
|---|---|---|
| Humain (console) | OIDC Authorization Code + PKCE, via BFF | Jetons détenus par le serveur ; navigateur : cookie de session `HttpOnly`, `Secure`, `SameSite` ; protection CSRF |
| Machine de l'établissement | OAuth 2.0 Client Credentials | Un client par intégration (H-12) ; secret en sandbox, `private_key_jwt` en production (Q-26) |
| API → Python | Jeton de service interne (Client Credentials) ou mTLS | Réseau interne seulement ; décision PAN-034 |

Fournisseur : Keycloak 26.x, un realm par environnement (Q-21). La documentation publique ne nomme pas Keycloak (Q-22).

MFA : obligatoire pour tous les utilisateurs humains en production (Q-23) ; WebAuthn préféré à l'OTP.

## 3. Validation des jetons et sessions

Validation de chaque jeton Bearer sur `/v1/**` :

| Contrôle | Règle |
|---|---|
| Signature | Algorithme attendu uniquement (liste fermée, jamais `none`) ; clé issue du JWKS de l'émetteur |
| Rotation JWKS | Cache des clés ; clé inconnue (`kid`) → un rechargement borné, puis refus |
| `iss` | Égal à l'émetteur configuré pour l'environnement |
| `aud` | Contient l'audience de l'API PANOPTES |
| `exp`, `nbf`, `iat` | Vérifiés ; tolérance d'horloge courte (proposé : 30 s) |
| Client | `azp`/`client_id` correspond à une intégration active d'un tenant actif |
| Scopes | Requis par opération ; contrôlés en plus des permissions PANOPTES |

Durées proposées :

| Élément | Durée proposée |
|---|---|
| Jeton d'accès (machine) | 5 min |
| Jeton d'accès (console, côté serveur) | 5 min |
| Refresh token (console) | Rotation à chaque usage ; détection de réutilisation → révocation de la famille |
| Session console inactive | 15 min |
| Session console maximale | 8 h |

Déconnexion : fin de la session locale, déconnexion OIDC (RP-initiated), back-channel logout reçu de Keycloak. Désactivation d'un utilisateur ou d'une intégration : effet sur la base PANOPTES immédiat, les jetons d'accès restants expirent en 5 min au plus.

## 4. Isolation multi-tenant

| Couche | Contrôle |
|---|---|
| Identité | Tenant déduit de l'intégration ou de l'appartenance ; un tenant contradictoire dans la requête est rejeté |
| Application | Contexte tenant obligatoire ; absence = refus ; ressource d'un autre tenant = 404 |
| Base | PostgreSQL partagé ; `tenant_id` sur chaque table métier ; RLS **activée et `FORCE`** ; rôle applicatif distinct du propriétaire, sans `BYPASSRLS` ni superutilisateur ; contexte posé par `set_config('app.tenant_id', …, true)` dans la transaction ; clés étrangères composites incluant `tenant_id` |
| Pool de connexions | Contexte local à la transaction : il ne survit pas au retour au pool (test sous concurrence) |
| Tâches de fond | Chaque tâche porte son tenant et s'exécute dans son contexte |
| Python | Une requête = un tenant ; aucune persistance ni cache de données |
| Caches | Clé préfixée par tenant ; aucune donnée métier en cache partagé au MVP |
| Fichiers, exports | Chemins préfixés par tenant ; autorisation vérifiée à chaque accès |
| Événements, webhooks | Destinations par tenant ; aucun contenu d'un autre tenant |
| Journaux | Identifiants techniques seulement |

**Limites de la RLS (à accepter explicitement) :**
- elle ne protège pas contre une injection SQL capable de modifier le contexte de session ;
- elle ne protège pas contre un administrateur de base ou un rôle privilégié ;
- elle protège contre un filtre oublié dans le code.

Option future : base dédiée par client, même schéma (Q-07).

## 5. Rôles et permissions

Rôles de base (C-18). Les permissions sont des droits fins ; les rôles en sont des ensembles par défaut.

| Rôle | Portée | Résumé |
|---|---|---|
| `PLATFORM_ADMIN` | Plateforme | Exploite les tenants. **Aucun accès au contenu** ; accès exceptionnel (break-glass) justifié, approuvé, limité dans le temps, audité |
| `TENANT_OWNER` | Tenant | Responsable du contrat ; nomme les `TENANT_ADMIN` |
| `TENANT_ADMIN` | Tenant | Utilisateurs, paramètres, intégrations ; pas d'accès aux dossiers AML |
| `FRAUD_ANALYST` | Tenant, domaine fraude | Alertes et dossiers fraude |
| `AML_ANALYST` | Tenant, domaine AML | Alertes et dossiers AML |
| `COMPLIANCE_OFFICER` | Tenant, domaine AML | Supervise l'AML ; approuve les règles AML |
| `AUDITOR` | Tenant | Lecture seule, durée limitée, consultations auditées |
| `INTEGRATION_SERVICE` | Une intégration | Machine ; scopes de l'API publique seulement |

Matrice proposée (✔ = par défaut, — = refusé) :

| Permission | PLATFORM_ADMIN | TENANT_OWNER | TENANT_ADMIN | FRAUD_ANALYST | AML_ANALYST | COMPLIANCE_OFFICER | AUDITOR | INTEGRATION_SERVICE |
|---|---|---|---|---|---|---|---|---|
| tenant.manage (création, suspension) | ✔ | — | — | — | — | — | — | — |
| users.manage | — | ✔ | ✔ | — | — | — | — | — |
| integrations.manage | — | ✔ | ✔ | — | — | — | — | — |
| transactions.write | — | — | — | — | — | — | — | ✔ |
| transactions.read | — | — | — | ✔ | ✔ | ✔ | ✔ | ✔ |
| fraud.alerts.work | — | — | — | ✔ | — | — | — | — |
| fraud.assessments.read | — | — | — | ✔ | — | — | ✔ | ✔ (Q-18) |
| fraud.rules.approve | — | — | — | supervision | — | — | — | — |
| aml.alerts.work | — | — | — | — | ✔ | ✔ | — | — |
| aml.cases.read | — | — | — | — | ✔ | ✔ | ✔ | — |
| aml.rules.approve | — | — | — | — | — | ✔ | — | — |
| audit.read | — | ✔ | — | — | — | ✔ | ✔ | — |

« supervision » : ensemble de permissions attribuable par domaine (Q-20), pas un rôle fixe. Séparation des tâches : l'auteur d'une règle ne peut pas l'approuver.

Correspondance avec le cahier §2 : « Investigateur / superviseur » → permissions de supervision par domaine ; « Ingénieur intégration » (humain) → `TENANT_ADMIN` ou ensemble `integrations.manage` ; `INTEGRATION_SERVICE` est une machine.

## 6. Pseudonymisation et données personnelles

- L'établissement remplace ses identifiants (clients, comptes) par des **références opaques** avant l'envoi ([ADR-017](decisions/ADR-017-pseudonymisation.md)).
- Un simple hachage (SHA-256 d'un numéro de compte) **ne suffit pas** : l'espace des valeurs est petit, le hachage se retrouve par force brute. Mécanismes acceptables : tokenisation (table de correspondance détenue par l'établissement) ou HMAC avec une clé secrète détenue par l'établissement.
- PANOPTES ne détient pas la clé de réidentification.
- Les traitements nominatifs (KYC, sanctions) sont hors MVP et devront être isolés (Q-25).
- Champs libres (`payment_reference`) : risque de données personnelles ; à traiter par PAN-017.

## 7. Chiffrement et secrets

- TLS 1.2 minimum (1.3 préféré) sur toutes les connexions externes ; TLS interne selon l'hébergement (Q-07).
- Chiffrement au repos de la base et des sauvegardes (fourni par l'hébergeur ou le stockage).
- Secrets dans un coffre (choix lié à Q-07) ; jamais dans le dépôt ; `.env.example` sans valeur.
- Secrets de webhooks et de clients : affichés une fois, stockés chiffrés ou hachés selon l'usage, rotation sans interruption.

## 8. Sécurité entre services

- Python n'est joignable que depuis l'API (réseau interne).
- Chaque appel est authentifié ; une requête porte un seul tenant ; pas de donnée persistée côté Python.
- Webhooks sortants : destinations HTTPS uniquement ; résolution DNS contrôlée contre les adresses internes (SSRF) ; pas de redirection suivie.

## 9. Audit

Ajout seul, rôle applicatif sans `UPDATE` ni `DELETE` ([ADR-010](decisions/ADR-010-audit.md)). Événements audités : connexions, changements de permissions, intégrations et secrets, règles, transitions d'alerte, consultations de dossiers AML et de pièces, exports, accès break-glass. Échec d'écriture d'audit = échec de l'action.

## 10. Environnements

| Environnement | Données | Identités |
|---|---|---|
| Local / CI | Synthétiques | Émetteur de test, interdit hors local et CI (testé) |
| Sandbox client | Synthétiques ; déploiement séparé (Q-16) | Realm et clients distincts |
| Production | Réelles pseudonymisées | Realm distinct ; MFA |

Aucun agent de code n'accède à la production ni à ses secrets.

## 11. Menaces prioritaires

Analyse complète : PAN-017. Déjà identifiées : fuite entre tenants, vol de session, vol de secret client, rejeu de webhook, SSRF via webhook, injection SQL, divulgation d'une surveillance AML à la personne concernée (Q-18), injection de prompt dans les outils agentiques.
