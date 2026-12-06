#!/usr/bin/env bash
# Exécuté une seule fois par l'image postgres, à la création du volume.
# Crée deux comptes sans droits d'administration (ADR-003) :
#   - PANOPTES_DB_MIGRATOR_USER : propriétaire du schéma « panoptes », exécute les migrations Flyway ;
#   - PANOPTES_DB_APP_USER      : compte de platform-api, jamais propriétaire, soumis à la RLS.
# Les droits du compte applicatif sur les tables sont accordés par les migrations elles-mêmes.
set -euo pipefail

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  -v app_user="$PANOPTES_DB_APP_USER" -v app_password="$PANOPTES_DB_APP_PASSWORD" \
  -v migrator_user="$PANOPTES_DB_MIGRATOR_USER" -v migrator_password="$PANOPTES_DB_MIGRATOR_PASSWORD" \
  -v db="$POSTGRES_DB" <<'SQL'
CREATE ROLE :"migrator_user" LOGIN PASSWORD :'migrator_password'
  NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
CREATE ROLE :"app_user" LOGIN PASSWORD :'app_password'
  NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
GRANT CONNECT ON DATABASE :"db" TO :"migrator_user";
GRANT CONNECT, TEMPORARY ON DATABASE :"db" TO :"app_user";
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA panoptes AUTHORIZATION :"migrator_user";
REVOKE ALL ON SCHEMA panoptes FROM PUBLIC;
GRANT USAGE ON SCHEMA panoptes TO :"app_user";
-- Le compte applicatif ne crée rien : ni dans « panoptes » ni dans « public ».
SQL
