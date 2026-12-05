# ADR-018 — Socle technologique et versions

**Statut : PROPOSÉ** · vérification documentaire du 2026-12-05 · aucune installation, aucun test de compatibilité exécuté

## Contexte
La mission demande de vérifier les versions envisagées : Java 25 LTS, Spring Boot 4.2.x, Python 3.13.x et la pile associée.

## Problème
Quelles versions retenir pour un support long, sans dépendance instable ?

## Matrice
Confiance : **O** = constaté sur une source officielle ; **S** = sources secondaires concordantes ; **?** = non confirmé.

| Composant | Envisagé | Constat au 2026-12-05 | Conf. | Recommandation | Risque |
|---|---|---|---|---|---|
| Java | 25 LTS | JDK 25 LTS sorti en septembre 2025, Premier Support Oracle jusqu'en septembre 2030. JDK 27 (non-LTS) sorti en septembre 2026. Prochaine LTS prévue : 29, en septembre 2027 | O | **Java 25** | Faible |
| Spring Boot | 4.2.x | 4.2.0 GA le 2026-11-19 ; Java 17 à 27 ; Spring Framework 7.1 ; Maven ≥ 3.6.3 ; GraalVM ≥ 25 pour le natif. Support OSS jusqu'au 2027-12-31 selon des sources secondaires | O / S | **Dernier correctif 4.2.x** au moment de PAN-006 | 4.2.0 n'a que deux semaines ; 4.1 n'est maintenu que jusqu'en juillet 2027 (S) |
| Spring Security | Resource Server | Version gérée par Spring Boot, non relevée | ? | Version gérée par Spring Boot | — |
| JUnit | 5 | Spring Boot 4 gère **JUnit Jupiter 6.x** | S | **JUnit 6** via Spring Boot (C-13) | Faible |
| Testcontainers | — | 2.x géré par Spring Boot 4 ; modules renommés (`testcontainers-junit-jupiter`, `testcontainers-postgresql`) | S | Version gérée par Spring Boot | Les anciens noms d'artefacts ne sont plus résolus |
| Flyway | — | Version et support de PostgreSQL 18/19 non vérifiés | ? | À vérifier dans PAN-009 | Moyen |
| Python | 3.13.x | 3.13 en maintenance **sécurité seule** (fin 2029-10) ; 3.14 en correction de bugs (fin 2030-10) ; 3.15 sortie en octobre 2026 | O | **Python 3.14** (C-14) | Faible |
| FastAPI | — | 0.163.0 (2026-11-14) ; Python 3.14 pris en charge depuis 0.118.3 | O | Version exacte verrouillée | Version 0.x : changements possibles entre mineures |
| Pydantic | — | 2.14 (octobre 2026) | O | 2.x | Faible |
| NumPy / SciPy / scikit-learn | — | Roues 3.14 disponibles (NumPy 2.x, SciPy ≥ 1.16.1, scikit-learn ≥ 1.7.2 ; 1.8 couvre 3.11 à 3.14) | O / S | À ajouter seulement avec PAN-035 et PAN-038 | Faible |
| XGBoost / LightGBM | — | Prise en charge de 3.14 non vérifiée | ? | Hors MVP | — |
| PostgreSQL | — | 18 : dernière mineure confirmée 18.6 (2026-08-13), une mise à jour de novembre est mentionnée mais non confirmée. **19 sortie le 2026-11-19** | O | **PostgreSQL 18** ; réévaluer 19 à sa deuxième mineure | 19 trop récente pour Flyway et Testcontainers (non vérifié) |
| Keycloak | — | 26.8.2 (2026-11-05) ; la branche 26.7 n'est plus maintenue depuis la sortie de 26.8 | O / S | Dernière 26.x ; plan de mise à jour régulier | Branches mineures à durée de vie courte |
| Node.js | — | 26 en LTS depuis octobre 2026 (fin 2029-04) ; 24 en LTS | O | **Node 24 ou 26 LTS**, choix dans PAN-008 | Faible |
| React | — | 19.2 (correctif 19.2.x) | S | 19.2.x | Faible |
| TypeScript | — | 7.0 stable (2026-07-08, compilateur Go) **sans API programmatique stable** ; 6.0 est la dernière version JavaScript | O / S | **TypeScript 6.x** tant que l'outillage (lint, éditeurs, MDX) n'a pas confirmé la 7 | Moyen si 7 adopté trop tôt |
| Vite / Vitest | — | Vitest 4.1 prend en charge Vite 8 ; Vitest exige Node ≥ 22.12 | S | Vite + Vitest 4.x | Faible |
| Playwright | — | 1.65.0 (2026-11-05) ; Node 22, 24 ou 26 | S | 1.65.x | Faible |
| Docker Compose, GitHub Actions | — | Non vérifiés | ? | Versions courantes | — |
| OpenAPI | 3.x | — | — | **OpenAPI 3.1** (schémas JSON Schema 2020-12) | Faible |

## Sources consultées (2026-12-05)
- Java : [Oracle Java SE Support Roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)
- Spring Boot : [System Requirements](https://docs.spring.io/spring-boot/system-requirements.html), [notes de version 4.2](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes), [coordonnées gérées](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html) (page non versionnée : versions exactes de JUnit et Testcontainers pour 4.2 non confirmées)
- Python : [python.org/downloads](https://www.python.org/downloads/), [PEP 745](https://peps.python.org/pep-0745/)
- FastAPI : [notes de version](https://fastapi.tiangolo.com/release-notes/) ; Pydantic : [annonce 2.14](https://pydantic.dev/articles/pydantic-v2-14-release)
- scikit-learn : [version 1.8](https://scikit-learn.org/stable/whats_new/v1.8.html) ; SciPy : [notes 1.16.1](https://docs.scipy.org/doc/scipy/release/1.16.1-notes.html)
- PostgreSQL : [politique de versions](https://www.postgresql.org/support/versioning/), [notes 18.6](https://www.postgresql.org/docs/release/18.6/), [annonce 19](https://www.postgresql.org/about/news/postgresql-19-released-3449/)
- Keycloak : [téléchargements](https://www.keycloak.org/downloads)
- Node.js : [releases](https://nodejs.org/en/about/releases/)
- TypeScript : [annonce 7.0](https://devblogs.microsoft.com/typescript/announcing-typescript-7-0/)
- Vitest : [Vitest 4.1](https://vitest.dev/blog/vitest-4-1.html) ; Playwright : [notes de version](https://playwright.dev/docs/release-notes)

Plusieurs valeurs proviennent des extraits de recherche, sans lecture complète des pages. Avant PAN-006 à PAN-009, chaque version doit être reconfirmée et verrouillée dans les fichiers de build.

## Technologies différées
| Technologie | Déclencheur d'introduction |
|---|---|
| Kafka | Débit, rejeu ou diffusion multi-consommateurs non couverts par PostgreSQL, **mesurés** ([ADR-005](ADR-005-traitement-asynchrone.md)) |
| Redis | Cache ou verrou dont le besoin est mesuré ; jamais source de vérité |
| Neo4j | Requêtes de graphe au-delà de 2 ou 3 sauts, trop lentes en SQL récursif sur des volumes réels |
| Kubernetes | Plusieurs services à orchestrer, exigences de disponibilité contractuelles (Q-07, Q-08) |
| Microservices | Un module dont la charge, l'isolation réglementaire ou le cycle de livraison diffère, démontré |
| XGBoost / LightGBM | Labels qualifiés et en nombre suffisant ([06 §5](../06-intelligence-artificielle.md#5-machine-learning)) |

## Avantages
Supports longs (Java 25 et Python 3.14 jusqu'en 2030).

## Limites
Spring Boot 4.2 est très récent.

## Conséquences
Q-12 se tranche en validant cet ADR.
