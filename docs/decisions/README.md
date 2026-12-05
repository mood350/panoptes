# Décisions d'architecture (ADR)

Un ADR (Architecture Decision Record) est une fiche courte : contexte, problème, options, recommandation, avantages, limites, conséquences.

**Statuts.** PROPOSÉ → VALIDÉ (par un humain, nom et date indiqués) → IMPLÉMENTÉ (présent dans le code et vérifié). Également REPORTÉ, et pour les ADR seulement : REJETÉ et REMPLACÉ (la fiche est conservée).

**Au 2026-12-05 : aucun ADR n'est VALIDÉ.**

| ADR | Sujet | Statut | À valider avant |
|---|---|---|---|
| [001](ADR-001-monorepo.md) | Monorepo et organisation du dépôt | PROPOSÉ | PAN-001 |
| [002](ADR-002-monolithe-modulaire.md) | Monolithe modulaire et frontières | PROPOSÉ | PAN-006 |
| [003](ADR-003-isolation-tenant.md) | Isolation entre tenants (RLS) | PROPOSÉ | PAN-013 |
| [004](ADR-004-stockage.md) | Stockage, migrations, montants, temps | PROPOSÉ | PAN-009 |
| [005](ADR-005-traitement-asynchrone.md) | Traitement asynchrone sans broker | PROPOSÉ | PAN-025 |
| [006](ADR-006-contrat-java-python.md) | Contrat Java ↔ Python | PROPOSÉ | PAN-007 |
| [007](ADR-007-modele-transactions.md) | Transaction et TransactionLeg | PROPOSÉ | PAN-005 |
| [008](ADR-008-identite-keycloak-oidc.md) | Keycloak, OIDC, OAuth 2.0, JWT | PROPOSÉ | PAN-019 |
| [009](ADR-009-separation-fraude-aml.md) | Séparation fraude / AML | PROPOSÉ | PAN-014 |
| [010](ADR-010-audit.md) | Journal d'audit | PROPOSÉ | PAN-022 |
| [011](ADR-011-moteur-de-regles.md) | Règles déclaratives | PROPOSÉ | PAN-014 |
| [012](ADR-012-pieces-jointes.md) | Pièces jointes | PROPOSÉ, options ouvertes | PAN-032 |
| [013](ADR-013-bff-navigateur.md) | Connexion navigateur par BFF | PROPOSÉ | PAN-044 |
| [014](ADR-014-conventions-api-publique.md) | Conventions de l'API publique | PROPOSÉ | PAN-012 |
| [015](ADR-015-webhooks.md) | Webhooks signés | PROPOSÉ | PAN-043 |
| [016](ADR-016-documentation-et-portail.md) | Deux espaces documentaires, portail | PROPOSÉ | PAN-049 |
| [017](ADR-017-pseudonymisation.md) | Pseudonymisation | PROPOSÉ | PAN-005 |
| [018](ADR-018-socle-technologique.md) | Socle technologique et versions | PROPOSÉ | PAN-006 |

Questions ouvertes, hypothèses et incohérences : [questions-ouvertes.md](questions-ouvertes.md).

ADR à ouvrir plus tard, quand le besoin existe : déploiement et résidence des données, observabilité, caractéristiques et registre de modèles (avant tout ML), analyse de graphes, traitements nominatifs.

## Validation d'un ADR
Remplacer la ligne de statut par `**Statut : VALIDÉ** · <date> · <nom>`, puis mettre à jour ce tableau dans la même PR.
