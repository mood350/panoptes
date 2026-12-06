# infrastructure/identity

Fournisseur d'identité de développement : **Keycloak**, démarré par `docker-compose.yml` en mode `start-dev` (base H2 locale, volume `keycloak-data`).

- Console d'administration : http://127.0.0.1:8180 (identifiants de développement dans `.env`).
- Aucun realm PANOPTES n'est encore défini. Le realm, les clients OIDC et les rôles seront ajoutés ici par PAN-002 (export versionné, sans secret réel).
- Ce mode n'est pas utilisable en production.
