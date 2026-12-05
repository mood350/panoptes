# ADR-013 — Connexion depuis le navigateur : Backend for Frontend

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
La console React manipule des données financières et des dossiers confidentiels. Un jeton stocké dans le navigateur peut être volé par une faille XSS.

Référence : RFC 10017 « OAuth 2.0 for Browser-Based Applications » (BCP 212, août 2026), §6.1 sur le BFF ; RFC 9700 (bonnes pratiques de sécurité OAuth 2.0). Recherche faite le 2026-12-05 ; texte complet du RFC non relu.

## Problème
Comment connecter un utilisateur sans exposer de jeton au navigateur ?

## Options
| Option | Principe | Risque principal |
|---|---|---|
| SPA client public, jetons en mémoire | Le navigateur détient les jetons | Un script malveillant peut les utiliser ou les exfiltrer |
| Token-mediating backend | Le serveur obtient les jetons et les transmet au navigateur | Jeton d'accès toujours exposé |
| **BFF** | Le serveur détient les jetons ; le navigateur n'a qu'un cookie de session | Le serveur devient un composant de sécurité critique ; CSRF à traiter |

## Recommandation
BFF intégré à l'API Spring Boot, avec deux chaînes de sécurité :
1. **Console (`/bff/**`, puis API interne de la console)** : Spring Security en client OAuth confidentiel, Authorization Code + PKCE, session serveur, cookie `HttpOnly`, `Secure`, `SameSite` (Strict ou Lax, à fixer), protection CSRF ; jetons et refresh tokens uniquement côté serveur.
2. **API publique `/v1/**`** : Resource Server, jeton Bearer, sans session.

Sessions stockées en PostgreSQL (Q-19). Déconnexion : fin de session locale, déconnexion OIDC côté Keycloak, back-channel logout.

## Avantages
Aucun jeton dans le navigateur. Révocation centralisée.

## Limites
L'API garde un état (les sessions). XSS reste dangereux : un script peut agir pendant la session, même s'il ne peut pas voler de jeton. Une politique de sécurité du contenu (CSP) reste nécessaire.

## Conséquences
Nouveau ticket PAN-044. La console et l'API publique sont deux surfaces distinctes, avec des tests distincts.
