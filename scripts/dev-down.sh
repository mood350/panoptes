#!/usr/bin/env bash
# Arrête l'environnement local en conservant les données (volumes).
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose down
