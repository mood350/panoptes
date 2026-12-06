# infrastructure/docker

- Chaque service a son `Dockerfile` à côté de son code (`services/*/Dockerfile`).
- L'orchestration locale est dans `docker-compose.yml` à la racine.
- Toutes les images de base sont épinglées par version **et** par digest. Pour mettre à jour : vérifier la nouvelle étiquette, relever son digest (`docker buildx imagetools inspect <image>:<tag>`), mettre à jour les deux, relancer la CI.
