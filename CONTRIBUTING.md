# Contributions

PANOPTES est un projet open source sous [licence MIT](LICENSE). Les contributions sont les bienvenues, dans les conditions ci-dessous.

## Licence des contributions

- En proposant une contribution (pull request, correctif, documentation), vous acceptez qu'elle soit distribuée sous la licence MIT du projet.
- Vous confirmez avoir le droit de la soumettre : c'est votre travail, ou celui d'un tiers dont la licence est compatible et que vous signalez.
- N'incluez aucun code, texte ou image dont vous n'êtes pas sûr des droits.
- Aucun accord de contribution (CLA) n'est exigé à ce jour.

## Déroulement

1. **Issue d'abord** pour tout changement important : décrivez le besoin avant d'écrire du code.
2. **Une branche par tâche**, à partir de `main` : `feature/<sujet>`, `fix/<sujet>`, `docs/<sujet>` ou `chore/<sujet>`.
3. **Pull request** vers `main`. Décrivez l'objectif, les fichiers modifiés, les tests exécutés et leurs résultats, ainsi que les limites connues.
4. **Fusion automatique.** Une PR est fusionnée automatiquement dès que toutes ses vérifications CI sont vertes (workflow `.github/workflows/auto-merge.yml`). Les brouillons et les PR qui modifient `.github/` ne sont fusionnés qu'après la revue et l'approbation d'un mainteneur ([CODEOWNERS](.github/CODEOWNERS)).
5. **Vérifications CI au vert** avant fusion. Aucun test, contrôle ou scan n'est désactivé ou affaibli pour faire passer une PR.

## Tests

- Toute modification de code ajoute ou adapte ses tests.
- Indiquez dans la PR les commandes lancées et leurs résultats exacts. Un test non exécuté est signalé comme tel.
- Données **synthétiques** uniquement : jamais de données personnelles, financières ou de clients réelles.

## Dépendances

Toute nouvelle dépendance est justifiée dans la PR, avec :
- sa licence et sa compatibilité avec la licence MIT du projet ;
- ses obligations d'attribution ou de redistribution ;
- ses vulnérabilités connues au moment de l'ajout ;
- une version exacte, verrouillée dans le fichier de dépendances.

L'inventaire est tenu dans [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Traçabilité

- Commits clairs, un sujet par commit, liés à l'issue ou au ticket concerné.
- Commits avec l'adresse « noreply » de GitHub de préférence à une adresse personnelle.
- Le code produit avec l'aide d'un outil d'IA est relu par un humain comme tout autre code ; le contributeur en reste responsable.

## Issues et sécurité

- Vulnérabilité : **pas d'issue publique**, voir [SECURITY.md](SECURITY.md).
- Pas de secret, de donnée personnelle ou de donnée financière réelle dans une issue, une PR ou un fichier.
- Les règles applicables aux agents de code sont dans [AGENTS.md](AGENTS.md).
