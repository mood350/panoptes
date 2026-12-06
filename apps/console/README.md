# apps/console — réservé

Emplacement de la future console web (Next.js, TypeScript, App Router). **Aucun code ici avant PAN-008.**

Règles déjà fixées :
- la console n'est qu'une interface : l'authentification, les jetons OAuth, l'autorisation et l'isolation entre établissements restent dans `services/platform-api` (BFF) ;
- aucun jeton dans le navigateur, aucune donnée d'établissement dans un cache partagé ;
- versions exactes, `package-lock.json` versionné, Node.js selon `.nvmrc` à la racine.
