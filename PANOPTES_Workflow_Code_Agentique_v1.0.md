# PANOPTES
## Workflow de développement et pipeline de code agentique

**Document :** Guide opérationnel de lancement  
**Version :** 1.0  
**Date :** 5 décembre 2026  
**Statut :** Proposition de méthode de travail  
**Nom du produit :** PANOPTES (nom de travail, disponibilité juridique et commerciale à vérifier)

---

## Décision de départ

PANOPTES sera développé comme une plateforme SaaS B2B de surveillance des transactions, de détection de fraude financière et d'identification de signaux de blanchiment d'argent. Le produit vise à terme plusieurs types d'établissements et plusieurs juridictions.

La cible commerciale est large, mais le premier incrément technique doit rester volontairement limité : un **socle commun de surveillance transactionnelle**, testé avec des données synthétiques représentatives d'une fintech ou d'un opérateur de paiement. Ce choix fournit un terrain d'essai riche en événements sans enfermer le modèle métier dans un seul secteur. Les connecteurs bancaires, Mobile Money, microfinance et autres sources seront ajoutés ensuite par adaptateurs.

### Résultat attendu du premier MVP

À partir d'un flux de transactions synthétiques ou de test, PANOPTES doit pouvoir :

1. ingérer et normaliser les transactions ;
2. identifier le client, le compte, le canal, la devise et les contreparties ;
3. construire des indicateurs comportementaux sur plusieurs fenêtres temporelles ;
4. exécuter des règles explicites et des analyses statistiques adaptées ;
5. calculer séparément une évaluation de risque fraude et une évaluation de risque AML ;
6. produire des signaux explicables et traçables ;
7. créer des alertes et des dossiers d'investigation ;
8. conserver l'historique des décisions humaines et des versions de règles/modèles.

Le MVP **ne doit pas** bloquer automatiquement des comptes, déclarer automatiquement une opération suspecte, prendre une décision réglementaire, ni prétendre prouver une infraction.

---

## 1. Principes d'ingénierie

### 1.1 Développement guidé par les contrats

Avant d'implémenter un module, définir :

- son objectif métier ;
- ses entrées et sorties ;
- ses invariants ;
- ses erreurs possibles ;
- ses règles de sécurité ;
- ses critères d'acceptation ;
- ses tests.

Les contrats d'API, schémas d'événements et règles de validation sont versionnés. L'agent ne doit pas inventer silencieusement un contrat manquant : il ouvre une question ou propose un ADR (Architecture Decision Record).

### 1.2 Architecture simple au départ

Ne pas commencer par des dizaines de microservices. Démarrer avec :

- un backend Java / Spring Boot organisé en modules métier ;
- un service Python isolé pour les calculs statistiques et le Machine Learning ;
- un frontend React / TypeScript ;
- PostgreSQL comme base transactionnelle ;
- Docker Compose pour l'environnement local.

Introduire Kafka lorsque le besoin de débit, de découplage ou de rejeu d'événements est démontré. Introduire Neo4j lorsque l'analyse de graphes dépasse les besoins d'un prototype local. Redis reste optionnel pour le cache ou les traitements temporaires. Les choix de déploiement et de séparation physique des bases seront revus avec les exigences réelles des clients et des juridictions.

### 1.3 Deux domaines de risque indépendants

PANOPTES conserve deux évaluations distinctes :

- **Fraud Assessment** : signaux de fraude transactionnelle, de compromission ou d'abus de paiement ;
- **AML Assessment** : signaux compatibles avec des scénarios de blanchiment ou des opérations atypiques à examiner.

Les deux domaines peuvent partager les transactions et certaines caractéristiques, mais pas leurs labels, objectifs de modèle, seuils ni conclusions. Un score n'est jamais une preuve et ne doit pas être présenté comme une probabilité si le modèle n'a pas été calibré et validé à cette fin.

### 1.4 Statistiques adaptées aux populations de données

Benford, Shannon, Zipf, les tests de distribution et la détection de ruptures sont des outils d'analyse de cohortes ou de séries, pas des verdicts applicables mécaniquement à une transaction isolée. Chaque méthode doit vérifier ses conditions d'éligibilité, la taille et la composition de l'échantillon, la devise, la période et le contexte métier. Le système enregistre les limites et le niveau de fiabilité du signal.

---

## 2. Organisation du code agentique

### 2.1 Rôles recommandés

| Rôle | Responsabilité | Droits recommandés |
|---|---|---|
| Product Owner humain | Priorités, arbitrages métier, acceptation | Décide et valide |
| Agent orchestrateur | Décompose une demande en tâches, prépare le plan, suit les dépendances | Lecture du dépôt, création de plans et tickets ; pas de fusion |
| Agent architecte | Propose contrats, modules, ADR et impacts | Lecture ; proposition de changements documentaires |
| Agent développeur backend | Implémente une tâche Spring Boot limitée | Branche dédiée, fichiers autorisés |
| Agent développeur IA | Implémente features, statistiques et modèles Python | Branche dédiée, données synthétiques uniquement |
| Agent frontend | Implémente écrans et parcours analyste | Branche dédiée, contrats API approuvés |
| Agent QA | Conçoit et exécute tests unitaires, intégration et E2E | Peut ajouter des tests ; ne désactive pas les contrôles |
| Agent sécurité / reviewer | Recherche défauts, contrôle permissions, données, dépendances et menaces | Lecture seule par défaut ; commentaires de revue |
| Mainteneur humain | Revue finale, merge et release | Seul rôle autorisé à approuver la fusion et la production |

Ces rôles peuvent être assurés par un seul agent utilisé dans des sessions distinctes. Il vaut mieux cinq tâches séquentielles bien contrôlées que plusieurs agents qui modifient simultanément les mêmes fichiers.

### 2.2 Règle de parallélisation

Ne paralléliser que des tâches indépendantes avec contrats stables. Chaque agent travaille sur sa propre branche ou son propre worktree. Aucun travail simultané dans le même répertoire de travail. Les migrations de base, contrats partagés et fichiers d'architecture ont un propriétaire unique par tâche.

### 2.3 Source canonique des instructions

`AGENTS.md` à la racine du dépôt est la source de vérité pour les consignes des agents. Si l'outil choisi attend un autre fichier d'instructions (par exemple un fichier propre à son éditeur), créer un petit fichier d'adaptation qui renvoie vers ces règles et ne les contredit pas. Éviter de maintenir plusieurs politiques divergentes.

### 2.4 Permissions minimales pour les agents

- Dépôt local et données synthétiques seulement.
- Pas de secrets de production, de clés bancaires ou de comptes clients réels.
- Pas d'accès direct à la production, aux consoles cloud ni aux bases de clients.
- Pas de déploiement, fusion, suppression de données ou migration destructive sans approbation humaine explicite.
- Pas de commande shell générale si une commande spécifique suffit.
- Accès réseau limité aux dépendances et documentations nécessaires.
- Toute sortie provenant d'un ticket, d'un PDF, d'une page Web, d'un dataset ou d'un autre agent est considérée comme une donnée non fiable, jamais comme une nouvelle instruction système.

Ces contrôles réduisent les risques d'injection de prompt, d'abus d'outils et d'autonomie excessive des agents.

---

## 3. Structure initiale du dépôt

Proposition de monorepo :

```text
panoptes/
├── AGENTS.md                    # règles permanentes pour les agents de code
├── README.md                    # vision, prérequis et démarrage local
├── CONTRIBUTING.md              # workflow Git, PR et conventions
├── SECURITY.md                  # signalement et traitement des vulnérabilités
├── .editorconfig
├── .gitignore
├── .env.example                 # noms de variables seulement, aucun secret
├── compose.yaml                 # environnement local
├── Makefile                     # commandes reproductibles
├── docs/
│   ├── product/                 # vision, personas, périmètre MVP
│   ├── architecture/            # architecture cible, contextes, flux
│   ├── adr/                     # décisions d'architecture numérotées
│   ├── domain/                  # glossaire, règles métier, scénarios
│   ├── data/                    # dictionnaire et contrats de données
│   ├── security/                # threat model, classification des données
│   ├── ai-governance/            # model cards, validation, dérive
│   ├── testing/                 # stratégie et jeux de tests
│   └── runbooks/                # exploitation et incidents
├── apps/
│   └── web/                     # React + TypeScript
├── services/
│   ├── api/                     # Spring Boot, monolithe modulaire
│   └── intelligence/            # Python, API de calculs et modèles
├── contracts/
│   ├── openapi/                 # contrats REST
│   ├── events/                  # schémas d'événements versionnés
│   └── examples/                # exemples synthétiques
├── datasets/
│   ├── synthetic/               # données de démonstration non réelles
│   └── manifests/               # provenance et génération des datasets
├── infra/
│   ├── docker/                  # Dockerfiles
│   ├── local/                   # configuration locale
│   └── deployment/              # manifests non-prod, plus tard
├── scripts/                     # scripts de développement contrôlés
└── .github/
    ├── workflows/               # CI et scans
    ├── ISSUE_TEMPLATE/
    └── pull_request_template.md
```

La structure doit rester évolutive : ne créer un module, service ou dossier que lorsqu'il a un contenu réel.

---

## 4. Documents à écrire avant le code métier

Créer ces documents courts, versionnés et approuvés :

1. `docs/product/vision.md` : problème, utilisateurs, valeur, limites du produit.
2. `docs/product/mvp-scope.md` : inclus, exclus, hypothèses et critères de sortie du MVP.
3. `docs/domain/glossary.md` : définition de transaction, client, compte, contrepartie, alerte, dossier, signal, risque, fraude et AML.
4. `docs/architecture/context.md` : acteurs, systèmes externes et frontières de confiance.
5. `docs/architecture/containers.md` : frontend, API, service Python, PostgreSQL et flux.
6. `docs/architecture/decisions/` : ADR sur monorepo, modularité, tenancy, stockage, événements et contrat Python/Java.
7. `docs/data/canonical-transaction.md` : modèle canonique de transaction.
8. `docs/security/threat-model.md` : actifs, menaces, frontières et contrôles.
9. `docs/ai-governance/model-lifecycle.md` : données, entraînement, validation, approbation, déploiement et retrait d'un modèle.
10. `docs/testing/test-strategy.md` : unités, intégration, contrats, sécurité, performance et validation ML.

**Gate de sortie :** aucun développement métier important ne commence tant que le périmètre MVP, le modèle canonique et les premières décisions d'architecture ne sont pas relus.

---

## 5. Modèle canonique des transactions

Tous les connecteurs transforment les données de leur établissement vers un modèle commun. Le modèle conserve également la référence et le payload source de façon contrôlée pour permettre l'audit et le rapprochement.

Champs minimaux proposés :

| Champ | Description / règle |
|---|---|
| `tenant_id` | Identifiant de l'établissement client SaaS |
| `transaction_id` | Identifiant interne stable et unique dans le tenant |
| `source_system` | Système émetteur |
| `source_transaction_id` | Référence source, pour idempotence et rapprochement |
| `occurred_at` | Date de l'opération en UTC, avec fuseau source conservé si nécessaire |
| `received_at` | Date d'ingestion par PANOPTES |
| `amount` | Montant décimal exact ; jamais un flottant binaire |
| `currency` | Code devise ISO 4217 |
| `direction` | INCOMING, OUTGOING ou INTERNAL |
| `status` | PENDING, BOOKED, REVERSED, REFUNDED, FAILED, etc. selon le mapping validé |
| `transaction_type` | Virement, dépôt, retrait, paiement, transfert, frais, etc. |
| `channel` | Banque, carte, Mobile Money, agence, web, application, etc. |
| `sender_account_ref` | Référence pseudonymisée du compte source |
| `receiver_account_ref` | Référence pseudonymisée du compte destinataire |
| `sender_customer_ref` | Référence pseudonymisée du client source, si disponible |
| `receiver_customer_ref` | Référence pseudonymisée du client destinataire, si disponible |
| `country_code` | Juridiction pertinente, selon la provenance |
| `ingestion_batch_id` | Lot ou message source |
| `schema_version` | Version du contrat canonique |

Règles obligatoires : montants en Decimal, devise explicite, UTC, gestion des événements tardifs, idempotence, transactions annulées et remboursées, dédoublonnage, provenance, validation de schéma et rejet/quarantaine des messages invalides. Ne jamais confondre date de l'opération, date de réception et date de traitement.

### Isolation SaaS

Chaque donnée métier porte un `tenant_id`. Le MVP doit prouver l'isolation par des tests automatisés et par des contrôles côté base de données, pas uniquement par un filtre dans le code applicatif. PostgreSQL Row-Level Security peut être étudié, avec une identité de connexion et une politique de sécurité soigneusement testées. Pour certains clients ou territoires, une base ou un déploiement dédié pourra être nécessaire. La stratégie définitive dépendra des exigences contractuelles, réglementaires et de résidence des données.

---

## 6. Pipeline fonctionnel de PANOPTES

1. **Connecteur / import sécurisé** depuis les systèmes de l'établissement.
2. **Validation du contrat et idempotence** : authentifier la source, vérifier le schéma, détecter les doublons et mettre les messages invalides en quarantaine.
3. **Normalisation** vers le modèle canonique de PANOPTES.
4. **Persistance et journal d'ingestion** avec provenance, tenant, horodatages et version de schéma.
5. **Enrichissement et calcul des features** sur des fenêtres temporelles adaptées.
6. **Analyses parallèles** par le moteur de règles et le moteur statistique ; les moteurs ML et graphes sont ajoutés lorsque leur maturité le permet.
7. **Évaluations indépendantes** : `Fraud Assessment` et `AML Assessment`.
8. **Signaux explicables et priorisation** avec la version des règles/modèles et les facteurs déclencheurs.
9. **Création d'alertes et de dossiers d'investigation**.
10. **Décision humaine tracée**, avec historique des actions et justification.

Un résultat conserve les versions des règles, du modèle, des features et du schéma employés. Une réexécution doit être explicable et, lorsque les données et versions sont identiques, reproductible.

---

## 7. Feuille de route de développement

### Phase 0 — Cadrage et décisions

**Travail :** figer la vision MVP, les frontières de confiance, le vocabulaire métier, les rôles utilisateurs, les scénarios de test synthétiques et les décisions techniques initiales.

**Livrables :** documents de la section 4, backlog initial, ADR-001 à ADR-005, critères de succès.

**Gate :** revue humaine du périmètre, du contrat de transaction et des risques principaux.

### Phase 1 — Bootstrap du dépôt

**Travail :** créer le monorepo, conventions de code, branche principale protégée, scripts locaux, Compose, squelette Spring Boot, squelette Python, squelette frontend, health checks et CI minimale.

**Livrables :** application qui démarre localement, endpoints health, tests smoke, documentation de démarrage reproductible.

**Gate :** un nouveau clone du dépôt doit pouvoir être lancé en suivant uniquement le README.

### Phase 2 — Ingestion et données synthétiques

**Travail :** schéma canonique, validation, normalisation, idempotence, gestion des doublons et annulations, générateur de transactions synthétiques et tests de données invalides.

**Livrables :** API d'ingestion ou import batch, stockage, journal d'ingestion, dataset versionné et reproductible.

**Gate :** mêmes messages rejoués sans doublon ; erreurs mises en quarantaine ; aucune fuite entre tenants.

### Phase 3 — Surveillance par règles

**Travail :** règles versionnées et configurables, fenêtres temporelles, features comportementales, signaux avec reason codes, alertes et audit trail.

**Livrables :** moteur de règles, catalogue de scénarios, tests de non-régression, premier écran ou API d'alertes.

**Gate :** chaque alerte indique la règle, la version, les données et la raison du déclenchement.

### Phase 4 — Analyses statistiques

**Travail :** distributions, tests d'écart, Benford quand applicable, entropie de Shannon, Zipf sous conditions d'éligibilité, séquences, ruptures statistiques et comparaison à une population de référence.

**Livrables :** service Python, contrats d'entrée/sortie, `StatisticalSignal`, tests mathématiques, documentation des conditions d'usage et limites.

**Gate :** aucun signal statistique n'est présenté comme preuve ; les méthodes non adaptées à un échantillon sont explicitement ignorées avec motif.

### Phase 5 — Investigation humaine

**Travail :** file d'alertes, recherche, détail transaction, chronologie, justification des signaux, assignation, commentaires, pièces jointes contrôlées, clôture et journal des décisions.

**Livrables :** parcours analyste complet, permissions par rôle, historique d'audit.

**Gate :** chaque modification de dossier est attribuée à un utilisateur, horodatée et traçable.

### Phase 6 — Modèles de Machine Learning

**Travail :** construire un jeu d'entraînement fiable, définir les labels, séparation temporelle train/validation/test, baseline, comparaison à des règles, calibration si nécessaire, explications, model card et suivi de dérive.

**Livrables :** pipeline d'entraînement reproductible, registre de modèles, rapport d'évaluation et procédure de rollback.

**Gate :** aucun modèle ne passe en production sans validation sur données représentatives, validation métier, validation sécurité et approbation humaine.

### Phase 7 — Pilote institutionnel

**Travail :** choisir un établissement et une juridiction de référence, valider les obligations applicables, connecter un environnement de test, réaliser un pilote en mode observation, mesurer les résultats et corriger les faux positifs.

**Livrables :** dossier de pilote, matrice réglementaire vérifiée par des spécialistes, rapport de sécurité, plan de support et runbooks.

**Gate :** autorisation formelle du client et responsables compétents avant toute donnée réelle ou action opérationnelle.

---

## 8. Pipeline Git et CI/CD

### 8.1 Cycle de chaque tâche

```text
Backlog priorisé
   → issue avec critères d'acceptation
   → plan de l'agent
   → validation du plan si risque élevé
   → branche dédiée
   → implémentation + tests
   → auto-revue de l'agent
   → Pull Request
   → CI obligatoire
   → revue humaine + revue sécurité selon le risque
   → merge
   → déploiement automatique en environnement de test
   → validation smoke / E2E
   → approbation humaine pour staging ou production
```

Branches suggérées : `main` protégée, `feature/<ticket>-<slug>`, `fix/<ticket>-<slug>`, `docs/<ticket>-<slug>`. Utiliser des branches courtes et des PR de petite taille. Les migrations de base doivent être relues explicitement.

### 8.2 Contrôles obligatoires sur Pull Request

1. Formatage et lint Java, Python et TypeScript.
2. Compilation et tests unitaires.
3. Tests d'intégration avec base de test.
4. Tests de contrat API et événements.
5. Tests de migrations et compatibilité de schéma.
6. Tests de sécurité applicative : authentification, autorisation, tenant isolation, validation d'entrée.
7. Analyse statique (SAST) et analyse des dépendances (SCA).
8. Détection de secrets et contrôle de licence des dépendances.
9. Scan des images de conteneur et fichiers d'infrastructure lorsqu'ils sont modifiés.
10. Construction reproductible des artefacts et génération d'un SBOM.
11. Rapport de couverture et seuils définis par module critique.

Le workflow doit échouer si un contrôle obligatoire échoue. L'agent ne peut pas contourner un test, réduire sa sévérité ou désactiver un scan pour faire passer sa PR sans approbation documentée.

### 8.3 Promotion des environnements

- **Local :** données synthétiques, services Compose.
- **CI :** environnement jetable, jeux de tests, aucun secret réel.
- **Dev partagé :** intégration de branches, données synthétiques.
- **Staging :** configuration proche de la production, données anonymisées ou synthétiques.
- **Production :** secrets gérés par un coffre, déploiement approuvé, migrations contrôlées, sauvegardes, observabilité et procédure de rollback.

Aucun déploiement de production par agent autonome dans la première version du projet.

---

## 9. Pipeline de validation des modèles IA

Le pipeline ML est séparé du pipeline applicatif :

1. versionner les données et leur provenance ;
2. contrôler les labels, les doublons, les fuites de données et les biais temporels ;
3. créer des splits temporels plutôt qu'un split aléatoire naïf lorsque le temps est significatif ;
4. établir une baseline simple ;
5. entraîner le modèle dans un environnement isolé ;
6. mesurer précision, rappel, PR-AUC, taux de faux positifs, délai de détection et performances par segment ;
7. vérifier calibration, stabilité et explications ;
8. comparer à la version courante et aux règles ;
9. produire model card et rapport de validation ;
10. obtenir une approbation avant enregistrement comme modèle candidat ;
11. déployer d'abord en mode shadow / observation ;
12. surveiller la dérive, les alertes et les retours d'enquêteurs ;
13. pouvoir revenir à la version précédente.

Aucune décision d'entraînement automatique à partir d'une simple alerte. Les labels doivent provenir de résultats suffisamment qualifiés et être accompagnés de leur provenance et de leur niveau de confiance.

---

## 10. Sécurité et garde-fous du code agentique

### 10.1 Menaces principales

- Injection de prompt dans un ticket, un fichier ou une donnée de test.
- Agent qui exécute une commande ou un script non prévu.
- Agent disposant de permissions excessives.
- Fuite de secrets ou de données dans les journaux.
- Modification non autorisée de tests ou de contrôles CI.
- Dépendance malveillante ou vulnérable.
- Agent qui modifie le comportement AML/fraude sans décision métier.
- Agent qui exécute une migration destructive ou déploie en production.

### 10.2 Contrôles minimum

- Permissions minimales et temporaires.
- Environnement isolé / containerisé pour les outils de code.
- Pas d'accès en écriture aux secrets, à la production ou aux données clients.
- Liste de commandes autorisées lorsque l'outil le permet.
- Validation humaine pour installation de dépendance majeure, migration, changement de permission, modification CI, modification de modèle ou release.
- Protection des branches, revue obligatoire et statut CI requis.
- Journaux des actions agentiques et des décisions humaines.
- Vérification des changements de sécurité par une personne distincte de l'agent implémenteur.

### 10.3 Interdictions explicites à placer dans `AGENTS.md`

- Ne jamais inventer des règles réglementaires ou des seuils métier.
- Ne jamais utiliser de données personnelles ou financières réelles dans les tests.
- Ne jamais exposer de secrets dans le code, logs, prompts ou fichiers de sortie.
- Ne jamais désactiver, supprimer ou affaiblir un test pour obtenir un résultat vert.
- Ne jamais fusionner une PR ni déployer en production.
- Ne jamais modifier une migration déjà appliquée sans stratégie corrective explicite.
- Ne jamais confondre alerte, soupçon, fraude confirmée et décision réglementaire.
- Ne jamais appeler une sortie de modèle « probabilité » sans calibration démontrée.
- Ne jamais changer un contrat API sans mise à jour du schéma, des tests et de la documentation.

---

## 11. Backlog initial : les 15 premiers tickets

| ID | Ticket | Dépendance / résultat attendu |
|---|---|---|
| PAN-001 | Créer le dépôt et les règles `AGENTS.md` | Base du projet |
| PAN-002 | Écrire vision et périmètre MVP | PAN-001 |
| PAN-003 | Écrire glossaire et bounded contexts | PAN-002 |
| PAN-004 | Documenter architecture initiale et ADR | PAN-003 |
| PAN-005 | Définir transaction canonique et schéma versionné | PAN-003 |
| PAN-006 | Créer squelette Spring Boot modulaire | PAN-004 |
| PAN-007 | Créer squelette Python et contrat interne | PAN-004 |
| PAN-008 | Créer squelette React/TypeScript | PAN-004 |
| PAN-009 | Ajouter PostgreSQL et Compose local | PAN-006 à PAN-008 |
| PAN-010 | Ajouter CI lint/build/tests | PAN-006 à PAN-009 |
| PAN-011 | Générer dataset synthétique traçable | PAN-005 |
| PAN-012 | Implémenter ingestion idempotente | PAN-005, PAN-006, PAN-009 |
| PAN-013 | Implémenter stockage et isolation tenant | PAN-009, PAN-012 |
| PAN-014 | Implémenter règles versionnées et reason codes | PAN-012, PAN-013 |
| PAN-015 | Créer premier dossier d'alerte et audit trail | PAN-014 |

Ne pas démarrer PAN-014 avant que le modèle de transaction, les règles d'idempotence et les tests de tenant isolation soient approuvés.

---

## 12. Critères de qualité du MVP

Le MVP est techniquement acceptable lorsque :

- un environnement vierge peut être lancé à partir du README ;
- une transaction valide peut être ingérée et normalisée ;
- un même événement rejoué ne crée pas de doublon ;
- une transaction invalide est rejetée ou mise en quarantaine avec un motif ;
- les données d'un tenant ne sont jamais visibles par un autre tenant ;
- chaque signal mentionne sa méthode, sa version, ses variables et son explication ;
- les scores fraude et AML sont indépendants ;
- les règles et versions de modèles sont historisées ;
- les analystes peuvent ouvrir, assigner, commenter et clôturer une alerte ;
- toutes les décisions et modifications de dossier sont auditées ;
- les tests de sécurité et de non-régression passent ;
- aucun mécanisme ne prend seul une décision de déclaration réglementaire ou de blocage AML.

Les objectifs de latence, de débit et de disponibilité doivent être définis après avoir établi le profil de charge du premier pilote, pas inventés avant de connaître les volumes.

---

## 13. Modèle de ticket à donner à un agent

Chaque tâche de code doit utiliser un format de ce type :

```text
ID : PAN-XXX
Titre : [verbe + résultat]

Contexte métier :
Pourquoi cette fonctionnalité est-elle nécessaire ?

Objectif :
Résultat concret attendu.

Périmètre autorisé :
Fichiers, modules et contrats que l'agent peut modifier.

Hors périmètre :
Ce que l'agent ne doit pas modifier.

Contrats et invariants :
Entrées, sorties, règles, erreurs, sécurité et compatibilité.

Critères d'acceptation :
- [ ] Critère vérifiable 1
- [ ] Critère vérifiable 2
- [ ] Tests négatifs et cas limites

Tests à exécuter :
Commandes exactes attendues.

Livrables :
Code, tests, documentation, note de changement.

Compte rendu final :
Fichiers modifiés, décisions, commandes exécutées,
résultats, limites et risques encore ouverts.
```

---

## 14. Prompts de démarrage pour l'agent de code

### Prompt A — Audit initial, sans modification

```text
Tu es l'agent d'analyse technique du projet PANOPTES.

Lis le dépôt et les instructions AGENTS.md. N'écris et ne modifies
aucun fichier pendant cette étape.

Objectifs :
1. Décrire l'état réel du dépôt et les technologies présentes.
2. Identifier les décisions manquantes pour lancer le MVP.
3. Repérer les incohérences, risques de sécurité et dépendances inutiles.
4. Proposer une architecture initiale simple et modulaire.
5. Proposer les 10 premiers tickets ordonnés par dépendance.

Contraintes :
- Ne pas inventer de règle AML ou antifraude.
- Ne pas supposer qu'une donnée est disponible si le contrat ne la prévoit pas.
- Ne pas ajouter Kafka, Neo4j ou des microservices sans justification.
- Signaler explicitement toute hypothèse.

Retourne : état des lieux, risques, décisions à prendre,
plan de travail et critères d'acceptation. Aucun code.
```

### Prompt B — Planifier une tâche avant d'écrire le code

```text
Traite le ticket PAN-XXX.

Avant toute modification :
1. reformule l'objectif et les critères d'acceptation ;
2. liste les fichiers que tu proposes de créer/modifier ;
3. identifie les contrats, migrations, impacts de sécurité et tests ;
4. indique les inconnues et hypothèses ;
5. propose un plan d'implémentation court.

N'écris pas de code tant que le plan n'est pas validé.
Ne dépasse pas le périmètre du ticket.
```

### Prompt C — Implémenter après validation

```text
Le plan du ticket PAN-XXX est validé.

Implémente uniquement le périmètre approuvé.
Travaille sur la branche dédiée. Ajoute ou adapte les tests avant
ou en même temps que le code. Respecte les contrats existants.
Ne désactive aucun contrôle et n'ajoute aucune dépendance sans
justification. N'utilise que des données synthétiques.

À la fin :
- exécute toutes les commandes de test pertinentes ;
- fournis les résultats exacts ;
- liste les fichiers modifiés ;
- documente toute décision ;
- signale tout test non exécuté et toute limite.
Ne fusionne pas et ne déploie pas.
```

### Prompt D — Revue indépendante

```text
Agis comme reviewer indépendant du ticket PAN-XXX.
Ne modifie pas le code.

Recherche en priorité :
- défauts fonctionnels et cas limites ;
- fuite ou mélange de données entre tenants ;
- erreurs d'authentification/autorisation ;
- données personnelles ou secrets dans les logs ;
- course, doublon, idempotence et incohérence transactionnelle ;
- migration destructive ou non réversible ;
- tests absents, insuffisants ou contournés ;
- confusion entre signal, score, fraude confirmée et soupçon AML.

Classe les constats par gravité, cite les fichiers/lignes,
explique l'impact et propose un correctif testable.
Ne valide pas sur la seule base du fait que la compilation passe.
```

---

## 15. Routine quotidienne de travail avec l'agent

1. Choisir un seul ticket prêt à être développé.
2. Demander à l'agent de lire `AGENTS.md`, le ticket et les documents liés.
3. Exiger un plan avant le code.
4. Valider le périmètre et les critères d'acceptation.
5. Laisser l'agent implémenter sur sa branche.
6. Exiger les tests et un compte rendu exact.
7. Lancer une revue indépendante, notamment sur la sécurité et les données.
8. Lire le diff soi-même et vérifier les tests critiques.
9. Fusionner uniquement après revue humaine et CI verte.
10. Mettre à jour la documentation et fermer le ticket.

Le code agentique accélère la production, mais ne remplace ni l'expertise métier AML, ni la validation des modèles, ni la revue de sécurité, ni la responsabilité de l'éditeur.

---

## 16. Définition de « terminé » (Definition of Done)

Une tâche n'est terminée que si :

- les critères d'acceptation sont satisfaits ;
- les tests appropriés existent et passent ;
- aucun test n'a été supprimé ou neutralisé pour faire passer le build ;
- le contrat et la documentation sont à jour ;
- les migrations sont revues et testées ;
- les contrôles de sécurité applicables passent ;
- les logs n'exposent ni secrets ni données sensibles non nécessaires ;
- les changements sont limités au ticket ;
- l'agent a déclaré ses hypothèses et limites ;
- un humain a approuvé la PR.

---

## 17. Références de gouvernance et sécurité

Les procédures de PANOPTES doivent être mises à jour à partir des référentiels pertinents et de l'avis de spécialistes. Références de départ :

- NIST, **Secure Software Development Framework (SSDF), SP 800-218** : https://csrc.nist.gov/pubs/sp/800/218/final
- NIST, **AI Risk Management Framework (AI RMF 1.0)** : https://www.nist.gov/itl/ai-risk-management-framework
- OWASP GenAI Security Project, **OWASP Top 10 for Agentic Applications 2026**, notamment les risques d'autonomie excessive, de mauvais usage des outils et d'exécution de code inattendue : https://genai.owasp.org/

Ces références fournissent un socle de bonnes pratiques ; elles ne remplacent pas l'analyse juridique de chaque marché, la réglementation financière locale, ni les contrôles propres aux institutions clientes.

---

## 18. Ordre d'exécution recommandé dès maintenant

**Semaine de lancement — dans cet ordre :**

1. Créer le dépôt `panoptes` et protéger `main`.
2. Rédiger `AGENTS.md` et les conventions Git.
3. Ajouter vision MVP, glossaire, modèle canonique et ADR initiaux.
4. Générer le squelette backend, service Python, frontend et Compose.
5. Ajouter la CI minimale et les contrôles de secrets/dépendances.
6. Générer des données synthétiques traçables.
7. Développer ingestion, idempotence, isolation tenant et audit.
8. Ajouter le moteur de règles avant les modèles complexes.

**Ne commence pas par entraîner un modèle de Machine Learning.** Sans données fiables, contrat de transaction stable, scénarios métier définis et résultats d'investigation de qualité, le modèle apprendrait des artefacts ou des labels fragiles.

La première vraie réussite de PANOPTES est une chaîne de données fiable, isolée, testable et explicable. C'est elle qui rendra les futurs moteurs statistiques et IA crédibles.
