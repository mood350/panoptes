# Avis relatifs aux composants tiers

PANOPTES est distribué sous [licence MIT](LICENSE). Cette licence s'applique au code et aux documents écrits pour PANOPTES. **Elle ne remplace ni ne modifie les licences des composants tiers**, qui restent soumis à leurs propres conditions.

## Inventaire

État au 2026-12-06 (`main` + PAN-002 lots A et B). **Le dépôt source ne contient aucun code tiers** : seuls des fichiers écrits pour PANOPTES et les scripts Maven Wrapper (Apache-2.0, en-tête conservé dans `mvnw` et `mvnw.cmd`). En revanche, **les artefacts construits à partir du dépôt embarquent des composants tiers** : le jar exécutable de `platform-api` et les images Docker de `platform-api` et `risk-engine`. Ces images sont construites localement et en CI ; elles ne sont pas publiées à ce jour. Si elles l'étaient, les composants ci-dessous seraient redistribués.

Inventaire établi à partir de ce qui est réellement embarqué :
- jar `platform-api` : contenu de `BOOT-INF/lib` après `./mvnw package`, licences relevées par CycloneDX (`org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeBom`, exécuté ponctuellement, non ajouté au projet) ;
- image `risk-engine` : paquets installés par `pip install --require-hashes -r requirements.txt` dans l'image de base épinglée, licences lues dans les métadonnées des paquets.

**Obligation à remplir avant toute publication d'un jar ou d'une image** : tous les jars embarqués ne contiennent pas leurs textes de licence (exemple vérifié : `logback-core-1.6.6.jar` n'a ni `LICENSE` ni `NOTICE`, seulement l'en-tête `Bundle-License`). Une publication devra donc être accompagnée d'un recueil des textes de licence et des fichiers `NOTICE` des composants Apache-2.0, produit avec la SBOM (PAN-020).

### platform-api (jar Spring Boot, image `eclipse-temurin:25.0.5.1_2-jre-noble`)

| Composants | Version | Licence (SPDX) |
|---|---|---|
| Spring Boot (`spring-boot`, `-autoconfigure`, `-actuator`, `-actuator-autoconfigure`, `-flyway`, `-health`, `-http-converter`, `-jackson`, `-jdbc`, `-micrometer-metrics`, `-micrometer-observation`, `-persistence`, `-servlet`, `-sql`, `-tomcat`, `-transaction`, `-validation`, `-web-server`, `-webmvc`, `-jarmode-tools`, chargeur du jar) | 4.2.0 | Apache-2.0 |
| Spring Framework (`spring-core`, `-beans`, `-context`, `-aop`, `-expression`, `-jdbc`, `-tx`, `-web`, `-webmvc`) | 7.1.0 | Apache-2.0 |
| Apache Tomcat embarqué (`tomcat-embed-core`, `-el`, `-websocket`) | 11.0.27 | Apache-2.0 |
| Jackson (`jackson-core`, `jackson-databind` 3.1.8 ; `jackson-annotations` 2.21) | 3.1.8 / 2.21 | Apache-2.0 |
| Hibernate Validator | 9.1.6.Final | Apache-2.0 |
| Jakarta Validation API | 3.1.1 | Apache-2.0 |
| Jakarta Annotations API | 3.0.0 | EPL-2.0 OR GPL-2.0-only WITH Classpath-exception-2.0 |
| HikariCP | 7.1.0 | Apache-2.0 |
| Flyway (`flyway-core`, `flyway-database-postgresql`), ajouté par PAN-002 lot B | 12.11.0 | Apache-2.0 (vérifié par CycloneDX ; aucune dépendance transitive nouvelle hors Jackson, déjà présent) |
| Pilote JDBC PostgreSQL (`org.postgresql:postgresql`) | 42.7.14 | BSD-2-Clause |
| Checker Qual (dépendance du pilote PostgreSQL) | 3.55.1 | MIT |
| Micrometer (`-core`, `-commons`, `-observation`, `-jakarta9`) | 1.18.0 | Apache-2.0 |
| HdrHistogram | 2.2.2 | CC0-1.0 OR BSD-2-Clause |
| Logback (`-classic`, `-core`) | 1.6.6 | EPL-2.0 OR LGPL-2.1-only (double licence, vérifiée dans le POM parent ; l'EPL-2.0 est retenue) |
| SLF4J (`slf4j-api`, `jul-to-slf4j`) | 2.0.20 | MIT |
| Log4j (`log4j-api`, `log4j-to-slf4j`) | 2.26.1 | Apache-2.0 |
| commons-logging | 1.4.0 | Apache-2.0 |
| JBoss Logging | 3.6.3.Final | Apache-2.0 |
| ClassMate | 1.8.0 | Apache-2.0 |
| JSpecify | 1.0.1 | Apache-2.0 |
| SnakeYAML | 2.7 | Apache-2.0 |
| Image de base : Eclipse Temurin JRE 25 (OpenJDK) sur Ubuntu 24.04 | 25.0.5.1_2 | GPL-2.0-only WITH Classpath-exception-2.0 (JRE) ; paquets Ubuntu sous leurs licences respectives |

### risk-engine (image `python:3.14.10-slim-trixie`)

| Composant | Version | Licence (SPDX) |
|---|---|---|
| FastAPI | 0.165.2 | MIT |
| Starlette | 1.10.0 | BSD-3-Clause |
| Uvicorn | 0.55.0 | BSD-3-Clause |
| h11 | 0.16.0 | MIT |
| AnyIO | 4.16.0 | MIT |
| idna | 3.21 | BSD-3-Clause |
| click | 8.5.1 | BSD-3-Clause |
| pydantic, pydantic-core, pydantic-settings | 2.14.4, 2.50.5, 2.16.4 | MIT |
| annotated-types, annotated-doc, typing-inspection | 0.8.0, 0.0.7, 0.4.5 | MIT |
| typing-extensions | 4.16.0 | PSF-2.0 |
| python-dotenv | 1.2.4 | BSD-3-Clause |
| opentelemetry-api | 1.46.1 | Apache-2.0 |
| pip (présent dans l'image de base) | 26.2.2 | MIT |
| Image de base : CPython 3.14.10 sur Debian 13 (trixie) | 3.14.10 | PSF-2.0 (CPython) ; paquets Debian sous leurs licences respectives |

### Images utilisées sans modification (non construites par PANOPTES)

| Image | Version | Licence | Remarque |
|---|---|---|---|
| PostgreSQL | 18.7-trixie | PostgreSQL | Téléchargée depuis son registre d'origine, non redistribuée par PANOPTES |
| Keycloak | 26.8.2 | Apache-2.0 | Idem ; seul le realm de développement (`infrastructure/identity/`) est écrit pour PANOPTES |

Toutes les licences ci-dessus sont permissives ou à copyleft faible limité au composant (EPL, LGPL en option, exception Classpath) ; elles sont compatibles avec la distribution de PANOPTES sous MIT tant que les composants ne sont pas modifiés et que leurs avis sont conservés.

### Autres éléments

| Élément | Provenance | Remarque |
|---|---|---|
| Exemples de code dans `docs-public/09-exemples-de-code.md` | Rédigés pour PANOPTES | Utilisent les bibliothèques standard de Java, Node.js et Python, et la bibliothèque `requests` (non incluse) |
| Contrat OpenAPI (`contracts/`) | Rédigé pour PANOPTES | Suit le format de la spécification OpenAPI 3.1 ; aucun texte de la spécification n'est copié |
| Références aux RFC (OAuth 2.0, Problem Details, etc.) | IETF | Citées, non reproduites |

## Outils de vérification du contrat (CI uniquement)

`tests/contracts/requirements.txt` verrouille, avec empreintes SHA-256, les outils qui valident le contrat OpenAPI et ses exemples. Ils sont seulement exécutés par la CI et en local : **ni inclus dans une image, ni redistribués**. Aucune vulnérabilité connue (pip-audit, 6 décembre 2026).

| Composant | Version | Licence (SPDX) |
|---|---|---|
| openapi-spec-validator | 0.9.0 | Apache-2.0 |
| openapi-schema-validator | 0.9.0 | BSD-3-Clause |
| jsonschema | 4.26.0 | MIT |
| jsonschema-path | 0.5.0 | Apache-2.0 |
| jsonschema-specifications | 2025.9.1 | MIT |
| referencing | 0.37.0 | MIT |
| rpds-py | 2026.9.1 | MIT |
| attrs | 26.1.0 | MIT |
| pathable | 0.6.0 | Apache-2.0 |
| lazy-object-proxy | 1.13.0 | BSD-2-Clause |
| rfc3339-validator | 0.1.4 | MIT |
| six | 1.17.0 | MIT |
| PyYAML | 6.0.4 | MIT |
| pydantic, pydantic-core, pydantic-settings | 2.14.4, 2.50.5, 2.16.4 | MIT |
| annotated-types, typing-inspection | 0.8.0, 0.4.5 | MIT |
| python-dotenv | 1.2.4 | BSD-3-Clause |
| typing-extensions | 4.16.0 | PSF-2.0 |

Toutes ces licences sont permissives et compatibles avec MIT. Comme rien n'est redistribué, aucun avis n'est à reproduire.

## Contrôle à chaque ajout de dépendance

Avant d'ajouter une dépendance, la pull request indique :

| Point | Question |
|---|---|
| Licence | Quelle licence (identifiant SPDX) ? Est-elle compatible avec une distribution sous MIT ? |
| Redistribution | Le composant est-il seulement utilisé pour construire ou tester, ou redistribué dans une image ou un paquet ? |
| Attribution | Faut-il reproduire un avis de copyright, un fichier `NOTICE` ou le texte de la licence ? |
| Vulnérabilités | Des vulnérabilités connues touchent-elles la version choisie ? |
| Version | La version exacte est-elle verrouillée ? |

Une licence à fort copyleft (par exemple GPL ou AGPL), une licence non standard ou l'absence de licence demande une décision explicite des mainteneurs avant tout ajout.

## SBOM (CycloneDX)

Une nomenclature logicielle (SBOM) au format **CycloneDX** sera produite par la CI dès que du code existera, pour chaque composant :
- Java : greffon CycloneDX pour Maven ;
- Python : outil CycloneDX pour Python, à partir des dépendances verrouillées ;
- console web : outil CycloneDX pour npm, à partir du fichier de verrouillage.

Les SBOM seront publiées avec chaque version. Ce fichier sera alors complété à partir d'elles, avec, pour chaque composant redistribué : nom, version, licence, avis de copyright et texte de licence lorsque la licence l'exige. Les outils exacts et leurs versions seront fixés lors de l'initialisation de la CI.
