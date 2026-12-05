# 09 — Feuille de route

Statut : PROPOSÉ · 2026-12-05. Tickets : [backlog/](backlog/README.md). Aucune durée estimée : taille d'équipe et disponibilités inconnues.

## 1. Jalons et portes de sortie

| Jalon | Tickets, dans l'ordre | Porte de sortie (validation humaine) |
|---|---|---|
| J0 Cadrage | 001 → 002 → 003 → 004 ; puis 005, 017, 018, 019 ; 016 en continu | ADR à valider avant J1 tranchés ; questions B tranchées ; périmètre, modèle et menaces relus |
| J1 Bootstrap | 006, 007, 008 → 010 → 046 ; 009 → 020 | Un clone neuf démarre en suivant le README ; CI, scans et contrôles documentaires verts |
| J2 Socle isolé | 021 → 013 → 022 → 024 ; 044 ; 045 ; 011 ; 012 → 023 | Rejeu sans doublon ; quarantaine ; aucune fuite entre tenants ; connexion BFF ; intégration machine |
| J3 Détection déterministe | 025 → 026 → 014 → 027 ; 028 → 015 | Chaque alerte indique règle, version, données, motif ; simulation sans effet |
| J4 Investigation | 029 → 030 → 031 → 032 → 033 | Parcours analyste complet, attribué et audité |
| J5 Statistiques | 034 → 035 → 036, 037, 038 | Méthodes non admissibles écartées avec motif ; mode dégradé prouvé |
| J6 Sortie MVP | 039, 040, 041 ; 047 → 048 ; 043, 049 si retenus ; 042 REPORTÉ | AT-01 à AT-13 vérifiés ou écart accepté par écrit |

Après MVP, hors backlog : ML supervisé, graphes, traitements nominatifs, connecteurs, packs réglementaires, SSO entreprise, assistant génératif, pilote.

## 2. Parallélisme possible

Seulement avec contrats stables et fichiers disjoints : 006 / 007 / 008 ; 044 / 045 ; 011 avec 013 ; 036 / 037 / 038 ; 016 avec tout. Migrations, contrats partagés et documents d'architecture : un seul propriétaire à la fois.

## 3. Chemin critique

001 → 002 → 003 → 004 → 006 → 010 → 009 → 021 → 013 → 022 → 012 → 025 → 026 → 014 → 015 → 029 → 030 → 031 → 032 → 033 → 040

(005 conditionne aussi 012 ; 019 conditionne 021 ; 028 conditionne 015 ; 044 conditionne 030.)

## 4. Décisions humaines par échéance

| Avant | Décisions |
|---|---|
| J1 | Q-05, Q-11, Q-12, Q-14, Q-20 ; ADR-001 à 004, 006 à 008, 017, 018 |
| J2 | Q-06, Q-18, Q-19, Q-21, Q-22, Q-23, Q-26 ; ADR-010, 013, 014 |
| J3 | Q-03, Q-04 ; ADR-005, 009, 011 |
| J4 | Q-15 ; ADR-012 |
| J6 | Q-08, Q-09, Q-10, Q-16, Q-24 ; ADR-015, 016 |
| Pilote | Q-01, Q-02, Q-07, Q-13, Q-17, Q-25 |

Si Q-03 n'est pas tranchée à temps, J3 avance avec des règles de démonstration **explicitement fictives**.

## 5. Cycle de chaque ticket

Fiche complète ([10 §3](10-developpement-agentique.md#3-modèle-de-ticket)) → plan de l'agent → validation humaine → branche dédiée → implémentation et tests → CI → revue (sécurité selon le risque) → fusion par un humain. Aucun agent ne fusionne ni ne déploie.

## 6. Risques principaux

| Risque | Conséquence | Maîtrise |
|---|---|---|
| Périmètre MVP très large | Aucun cycle complet livré | Jalons ; statistiques après investigation ; 042, 043, 049 conditionnels |
| Pas de métier validé (Q-02 à Q-04) | Détection correcte mais sans valeur démontrée | Règles de démonstration fictives ; PAN-016 lancé tôt |
| Fuite entre tenants | Rupture de confiance, incident juridique | ADR-003, tests d'accès croisé à chaque module, PAN-040 |
| Données synthétiques non représentatives | Aucune conclusion sur la performance | Aucune métrique de performance métier publiée |
| Comparaisons multiples en statistiques | Excès de faux signaux | Admissibilité, avertissements, mode expérimental |
| Documentation publique en avance sur le produit | Client induit en erreur | Statuts externes, bandeau, contrôles PAN-046 |
| Divulgation d'une surveillance AML par une intégration | Risque juridique pour l'établissement | Aucun résultat AML par API ni webhook (Q-18) |
| Dérive des agents de code | Contournement de contrôles | `AGENTS.md`, branche protégée, revue humaine |
