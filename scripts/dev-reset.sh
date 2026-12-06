#!/usr/bin/env bash
# Arrête l'environnement local et SUPPRIME ses volumes (base locale et Keycloak de développement).
# Ne concerne que les volumes du projet Compose « panoptes » de cette machine.
set -euo pipefail
cd "$(dirname "$0")/.."
if [ "${1:-}" != "--yes" ]; then
  read -r -p "Supprimer les données locales de développement ? [o/N] " answer
  [ "$answer" = "o" ] || { echo "Annulé."; exit 0; }
fi
docker compose down --volumes --remove-orphans
