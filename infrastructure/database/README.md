# infrastructure/database

## Comptes

`init/01-create-roles.sh` est exécuté **une seule fois** par l'image PostgreSQL, à la création du volume. Il crée :

| Compte | Variable | Rôle |
|---|---|---|
| Administrateur du conteneur | `POSTGRES_USER` | Initialisation seulement ; jamais utilisé par l'application |
| Compte de migration | `PANOPTES_DB_MIGRATOR_USER` | Propriétaire du schéma `panoptes` et de ses tables ; exécute Flyway au démarrage de `platform-api` |
| Compte applicatif | `PANOPTES_DB_APP_USER` | Seul compte qui sert les requêtes ; jamais propriétaire, soumis à la RLS |

Aucun des deux comptes n'est superutilisateur, ni ne peut créer de base ou de rôle, ni contourner la RLS (`NOBYPASSRLS`). Le compte applicatif ne peut rien créer, ni dans `panoptes` ni dans `public`. Ses droits sur les tables sont accordés table par table par les migrations.

Après une modification de `init/`, recréer le volume : `scripts/dev-reset.sh` (les données locales sont perdues).

## Schéma et isolation (PAN-002, ADR-003)

Migrations : `services/platform-api/src/main/resources/db/migration/`. `V1__identity_and_tenancy.sql` crée les établissements (`tenant`), les comptes (`user_account`), les appartenances et leurs rôles, les rôles de plateforme, les intégrations machine et le catalogue des rôles et permissions.

- RLS **activée et forcée** sur toute table hors catalogue ; un test échoue si une table est ajoutée sans cela.
- Le contexte est posé par `platform-api` au début de chaque transaction (`set_config(..., true)`) et disparaît à sa fin : une connexion rendue au pool n'en porte aucun.
- Sans contexte, le compte applicatif ne voit aucune ligne.
- Résolution d'une personne ou d'une intégration avant de connaître l'établissement : transaction en lecture seule, limitée au principal, inopérante dès qu'un contexte d'établissement est posé.

## Journal d'audit (PAN-002, ADR-010)

`V2__audit.sql` crée `audit_event` : acteur, action, cible, résultat, motif de refus, identifiant de corrélation. Uniquement des codes et des identifiants courts : ni contenu, ni jeton, ni cookie (contraintes de format en base, contrôle aussi dans l'application).

- Le compte applicatif n'a que `INSERT` et `SELECT` : il ne peut ni modifier, ni supprimer, ni vider le journal.
- Des déclencheurs refusent `UPDATE`, `DELETE` et `TRUNCATE`, même au propriétaire (protection contre l'erreur).
- RLS forcée : un établissement ne lit que ses événements ; les événements de plateforme (sans établissement) ne sont visibles que dans une transaction de plateforme (`app.platform_scope`).
- L'audit d'une action est écrit dans la même transaction : si l'audit échoue, l'action est annulée.

Ce journal n'est **pas inaltérable** : le propriétaire des tables peut désactiver les déclencheurs et un administrateur de base peut tout modifier, sans trace. La détection d'altération est prévue plus tard.

Limites (ADR-003) : la RLS ne protège ni contre une injection SQL capable de redéfinir le contexte, ni contre le propriétaire des tables ou un administrateur de base. Les requêtes doivent rester paramétrées.
