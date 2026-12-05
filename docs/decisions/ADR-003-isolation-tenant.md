# ADR-003 — Isolation entre tenants

**Statut : PROPOSÉ** · 2026-12-05

## Contexte
Chaque établissement est un tenant. L'isolation doit être prouvée par des tests et contrôlée en base, pas seulement par un filtre applicatif (workflow §5, cahier §9, AT-01).

## Problème
Comment empêcher toute lecture ou écriture entre tenants, même en cas d'oubli dans le code ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Filtre applicatif seul | Simple | Un oubli = une fuite. Rejeté |
| **Base partagée + Row-Level Security (RLS)** | Deuxième barrière en base, un seul schéma | Limites ci-dessous |
| Schéma par tenant | Séparation visible | Migrations multipliées |
| Base par tenant | Isolation la plus forte, résidence des données | Coût et exploitation élevés |

## Recommandation
Base partagée, `tenant_id` sur toute donnée d'un établissement, contrôle applicatif **et** RLS. Détails : [04-securite §4](../04-securite.md#4-isolation-multi-tenant).

- RLS activée et forcée (`FORCE ROW LEVEL SECURITY`) sur chaque table métier.
- Rôle applicatif distinct du propriétaire des tables et du rôle de migration, sans `BYPASSRLS` ni superutilisateur.
- Contexte tenant défini par transaction (`SET LOCAL` ou `set_config(..., true)`), jamais par session, à cause du pool de connexions.
- Clés primaires, unicités et clés étrangères incluant `tenant_id`.
- Un test échoue si une table métier n'a pas de politique RLS.

L'offre dédiée réutilise le même schéma sur une instance séparée.

## Avantages
Défense en profondeur. Code identique pour l'offre mutualisée et l'offre dédiée.

## Limites
- La RLS ne protège pas contre une injection SQL capable de redéfinir le contexte, ni contre un administrateur de base. Requêtes paramétrées obligatoires.
- Le surcoût de performance est à mesurer.

## Conséquences
Tests d'intégration sur un vrai PostgreSQL. Revue dédiée pour toute fonction ou vue à privilèges élevés.

## Questions ouvertes
Q-07, Q-16.
