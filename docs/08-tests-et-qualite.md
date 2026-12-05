# 08 — Tests et qualité

Statut : PROPOSÉ · 2026-12-05. Stratégie détaillée : PAN-018. Outils : [ADR-018](decisions/ADR-018-socle-technologique.md).

## 1. Niveaux de test

| Niveau | Java | Python | Frontend | Quand |
|---|---|---|---|---|
| Unitaires | JUnit 6 | Pytest | Vitest | Chaque ticket |
| Intégration | JUnit 6 + Testcontainers (PostgreSQL réel) | Pytest | — | Toute persistance |
| Contrats API / événements | Validation contre OpenAPI, exemples de `contracts/examples/` | Idem (contrat interne) | — | Tout changement de contrat |
| Idempotence et rejeu | Envois répétés et concurrents | — | — | Ingestion, tâches, webhooks |
| Autorisation et isolation tenant | Accès croisé lecture / écriture / référence, contexte absent, pool sous concurrence | Un tenant par requête | — | Toute donnée métier |
| Migrations | Base vide → dernière version ; contrôle « toute table métier a la RLS forcée » | — | — | Toute migration |
| Non-régression | Règles, méthodes statistiques, jeux synthétiques à graine fixe | Idem | — | Règles, méthodes |
| Bout en bout | — | — | Playwright | Parcours console |
| Architecture | Frontières de modules, `fraud` ⟂ `aml` | — | — | Chaque build |
| Sécurité | Secrets, analyse statique, dépendances, licences, images, SBOM (PAN-020) | Idem | Idem | Chaque PR |
| Documentation | Liens, exemples JSON validés, statuts, absence de détails internes dans `docs-public/` (PAN-046) | — | — | Chaque PR |

## 2. Données de test

Synthétiques uniquement (PAN-011) : graine et version → même jeu ; au moins deux tenants ; cas positifs, négatifs, limites, invalides, rejoués, tardifs. Aucune métrique de performance métier tirée de ces données.

## 3. Règles

- Ne jamais désactiver, supprimer ou affaiblir un test, un contrôle CI ou un scan.
- Un test n'est déclaré réussi que s'il a été exécuté ; les tests impossibles sont listés avec la raison.
- Seuils de couverture proposés par module critique dans PAN-018, approuvés par un humain.

## 4. Recette du MVP

AT-01 à AT-13 du cahier §11 ; correspondance dans [backlog/tracabilite.md](backlog/tracabilite.md).

## 5. Vérification documentaire de cette mission

Script local hors dépôt (non versionné), exécuté le 2026-12-05 ; résultats dans le rapport de mission. Il deviendra un contrôle CI avec PAN-046.
