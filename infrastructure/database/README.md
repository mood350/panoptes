# infrastructure/database

- `init/` : scripts exécutés **une seule fois** par l'image PostgreSQL, à la création du volume.
  - `01-create-app-role.sh` crée le compte applicatif `PANOPTES_DB_APP_USER`, sans droits d'administration (ni superutilisateur, ni création de base ou de rôle, ni contournement des politiques RLS).
- Le schéma (migrations Flyway) sera introduit avec le premier ticket qui stocke des données.
- Après une modification de `init/`, recréer le volume : `scripts/dev-reset.sh`.
