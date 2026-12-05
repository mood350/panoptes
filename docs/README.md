# Documentation interne PANOPTES

Usage interne uniquement. La documentation destinée aux clients est dans [docs-public/](../docs-public/README.md) ; ne jamais mélanger les deux.

Statut global au 2026-12-05 : **tout est PROPOSÉ.** Rien n'est VALIDÉ ni IMPLÉMENTÉ.

| Document | Contenu |
|---|---|
| [01-presentation](01-presentation.md) | Vision, utilisateurs, périmètre MVP, couches de conformité |
| [02-fonctionnement](02-fonctionnement.md) | Parcours d'une transaction et d'une alerte, mode dégradé |
| [03-architecture](03-architecture.md) | Vue d'ensemble, technologies, modules, structure du dépôt |
| [04-securite](04-securite.md) | Authentification, jetons, isolation, rôles, pseudonymisation |
| [05-donnees-et-transactions](05-donnees-et-transactions.md) | Transaction + TransactionLeg, champs, idempotence |
| [06-intelligence-artificielle](06-intelligence-artificielle.md) | Règles, statistiques, ML, scores, gouvernance |
| [07-api-et-integrations-internes](07-api-et-integrations-internes.md) | API publique, erreurs, contrat Java ↔ Python, webhooks |
| [08-tests-et-qualite](08-tests-et-qualite.md) | Niveaux de test, données de test |
| [09-roadmap](09-roadmap.md) | Jalons, chemin critique, décisions par échéance |
| [10-developpement-agentique](10-developpement-agentique.md) | Rôles d'agents, modèle de ticket, statuts |
| [decisions/](decisions/README.md) | ADR et [questions ouvertes](decisions/questions-ouvertes.md) |
| [backlog/](backlog/README.md) | Tickets et [traçabilité](backlog/tracabilite.md) |
| [glossary](glossary.md) | Glossaire |

Contrats : [contracts/](../contracts/examples/README.md).
