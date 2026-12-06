# PANOPTES

**Projet open source sous [licence MIT](LICENSE).**

PANOPTES est une plateforme destinée aux institutions financières. Elle doit aider les équipes habilitées à surveiller leurs transactions, à repérer des signaux de fraude et des signaux de blanchiment (AML) **à examiner**, et à documenter leurs décisions. PANOPTES ne prouve aucune infraction et ne prend aucune décision réglementaire à la place de l'établissement.

## Objectifs

- Recevoir les transactions des établissements de façon fiable : idempotence, montants décimaux exacts, devises explicites, horodatages en UTC.
- Produire des signaux de fraude et des signaux AML **séparés** et **explicables** : source, version de la règle ou de la méthode, variables utilisées, motifs, limites.
- Isoler strictement les données de chaque établissement.
- Garder la trace de chaque décision humaine.

## État du développement

**Phase de conception. Aucune fonctionnalité n'est disponible.** Le socle technique est en préparation ; aucun service PANOPTES n'est en ligne.

| Fonctionnalité prévue | Statut |
|---|---|
| Ingestion de transactions par API, avec idempotence | PLANIFIÉ |
| Règles configurables par l'établissement, versionnées et simulables | PLANIFIÉ |
| Évaluations fraude et AML séparées | PLANIFIÉ |
| Alertes, dossiers d'investigation, décisions tracées | PLANIFIÉ |
| Analyses statistiques expérimentales | PLANIFIÉ |
| Isolation des données entre établissements | PLANIFIÉ |
| Sandbox d'intégration | PLANIFIÉ |

## Technologies envisagées

| Composant | Technologie |
|---|---|
| Application principale | Java, Spring Boot (monolithe modulaire) |
| Service de calcul statistique | Python, FastAPI (sans accès direct à la base) |
| Console web | Next.js, TypeScript |
| Base de données | PostgreSQL |
| Identité | OpenID Connect, OAuth 2.0 (Keycloak) |
| Environnement local | Docker, Docker Compose |
| Contrat d'API | OpenAPI 3.1 |

Ces choix peuvent encore évoluer ; les versions seront fixées et vérifiées lors de l'initialisation du code.

## Documentation

- [Documentation client et intégration (préliminaire)](docs-public/README.md)
- [Contrat d'API proposé](contracts/openapi/public/panoptes-api-v1.proposed.yaml) et [exemples synthétiques](contracts/examples/README.md)
- [Sécurité et signalement de vulnérabilités](SECURITY.md)
- [Contributions](CONTRIBUTING.md)
- [Composants tiers](THIRD_PARTY_NOTICES.md)
- [Licence et historique des publications](docs-public/legal/licensing-history.md)

## Licence

PANOPTES est distribué sous licence MIT : voir [LICENSE](LICENSE). Copyright (c) 2026 Prince TANANKOUBOUSSI.

Vous pouvez utiliser, copier, modifier, fusionner, publier, distribuer, sous-licencier et vendre ce logiciel, y compris à des fins commerciales, à condition de conserver l'avis de copyright et le texte de la licence dans toute copie ou partie substantielle. Le logiciel est fourni « tel quel », sans garantie.

Les composants tiers restent soumis à leurs propres licences ([THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)).

PANOPTES ne fournit aucune garantie de conformité réglementaire.
