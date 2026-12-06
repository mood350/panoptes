#!/usr/bin/env bash
# Démarre l'environnement local et attend que tous les services soient sains.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -f .env ] || { cp .env.example .env; echo ".env créé depuis .env.example (valeurs locales fictives)."; }
docker compose up -d --build --wait
docker compose ps
