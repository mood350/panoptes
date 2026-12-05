# ADR-016 — Deux espaces documentaires et portail externe

**Statut : PROPOSÉ** · 2026-12-05 · aucune dépendance installée, aucun portail publié

## Contexte
La documentation externe fait partie du produit. La documentation interne contient des détails à ne pas publier : seuils, règles, architecture de sécurité.

## Problème
Comment séparer les deux espaces et quel outil retenir pour le portail externe ?

## Décision de structure
- `docs/` : interne. Français ; identifiants techniques en anglais.
- `docs-public/` : sources externes, organisées par tâche. Chaque page porte un statut externe (DISPONIBLE, BÊTA/SANDBOX, PLANIFIÉ, RETIRÉ).
- Aucune page externe n'est générée automatiquement depuis `docs/`. Tout passage de l'interne vers l'externe est relu (sécurité et conformité).
- Référence API générée depuis le contrat OpenAPI public **validé** uniquement.

## Options de portail
Recherche faite le 2026-12-05 ; seule la première et la dernière ligne ont été vérifiées sur les sources.

| Outil | Constat | Pour | Contre |
|---|---|---|---|
| **Docusaurus** | 3.10 est la dernière version 3.x ; la v4 est en préparation. Le plugin `docusaurus-plugin-openapi-docs` 5.x requiert 3.10 ou plus | MDX, onglets de langages, versions, i18n intégrée, référence OpenAPI interactive par plugin | Écosystème Node ; migration v4 à prévoir |
| Starlight (Astro) | Non vérifié | Léger, accessible | Référence OpenAPI par plugin tiers, non évalué |
| Redocly / Scalar seuls | Non vérifié | Excellente référence API | Ne couvrent pas les guides |
| Material for MkDocs | En maintenance ; fin de vie annoncée par le projet pour le 2027-05-05 | Simple | Écarté : fin de vie trop proche |

## Recommandation
Docusaurus, sur la dernière version stable au moment de PAN-049, avec plugin OpenAPI compatible et recherche locale ou hébergée (à choisir selon le coût). Hébergement statique séparé du produit. Français d'abord, i18n prête pour l'anglais (Q-24).

## Avantages
Guides et référence API dans un seul site, versionné avec le dépôt.

## Limites
Migration v4 probable à court terme. Contenu MDX à garder simple.

## Conséquences
PAN-046 (contrôles automatiques de la documentation) précède PAN-049 (portail).
