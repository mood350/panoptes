# Questions ouvertes, hypothèses et incohérences

Source de vérité pour les identifiants `Q-xx` (questions), `H-xx` (hypothèses) et `C-xx` (incohérences). Les autres documents renvoient ici.

Dernière mise à jour : 2026-12-05.

## 1. Questions ouvertes

Classement :
- **B : bloquante avant développement.** À trancher avant le jalon J1 (bootstrap).
- **D : décidable pendant le développement.** Au plus tard avant le ticket indiqué.
- **E : expert requis.** Métier, sécurité, conformité ou juridique.

Une question peut être B ou D et exiger aussi un expert.

### 1.1 Bloquantes avant développement (B)

| ID | Question | Recommandation | Pourquoi c'est important | Qui | Avant |
|---|---|---|---|---|---|
| Q-05 | Modèle de transaction : nomenclatures (types, canaux, statuts), parties obligatoires par type, précision des montants, équilibre des jambes | Adopter Transaction + TransactionLeg ([05](../05-donnees-et-transactions.md)) ; nomenclatures fermées mais extensibles ; montant positif, sens porté par la jambe ; aucune obligation d'équilibre | Tout le reste (ingestion, règles, API publique) dépend de ce contrat ; le changer après coûte une migration de données | Product Owner, données, expert métier | PAN-005 |
| Q-11 | Fournisseur d'identité | Keycloak auto-hébergé derrière une couche PANOPTES ([ADR-008](ADR-008-identite-keycloak-oidc.md)) | Conditionne connexion, intégrations machine, MFA et isolation | Sécurité, Product Owner | PAN-019 |
| Q-12 | Versions et outils | Matrice de [ADR-018](ADR-018-socle-technologique.md) : Java 25, Spring Boot 4.2.x, Python 3.14, PostgreSQL 18, Node.js 24 ou 26, TypeScript 6 ; outils des postes Windows à confirmer | Les versions fixent la durée de support et la compatibilité des dépendances | Équipe | PAN-006 |
| Q-14 | Pseudonymisation : qui la fait, avec quel mécanisme, réidentification nécessaire ? | L'établissement tokenise avant envoi ; PANOPTES ne reçoit que des références opaques ([ADR-017](ADR-017-pseudonymisation.md)) | Détermine les données personnelles que PANOPTES stocke, donc son exposition juridique | Sécurité, juridique | PAN-005 |
| Q-20 | Rôle superviseur absent de la liste des 8 rôles, alors que le cahier §2 le prévoit | Pas de rôle fixe : un ensemble de permissions de supervision attribuable, séparé par domaine ([04](../04-securite.md#5-rôles-et-permissions)) | Contrôle qualité, affectation et séparation des tâches | Product Owner, conformité | PAN-019 |

### 1.2 Décidables pendant le développement (D)

| ID | Question | Recommandation | Pourquoi c'est important | Avant |
|---|---|---|---|---|
| Q-04 | Méthode des scores fraude / AML, critères de création, regroupement et priorité des alertes | Pas de score numérique au MVP tant que la méthode n'est pas validée ; niveau de priorité dérivé de la sévérité configurée des règles ([06](../06-intelligence-artificielle.md#7-scores)) | Un score arbitraire serait lu comme une mesure de risque | PAN-028 |
| Q-06 | Événements tardifs et corrections : faut-il réévaluer ? Que devient l'alerte ? | Réévaluer à chaque nouvelle version ; enrichir l'alerte existante plutôt que d'en créer une ; ne jamais supprimer un signal | Doublons d'alertes ou alertes fondées sur des données périmées | PAN-012 |
| Q-08 | Volumes, latence, débit, SLA, RTO/RPO | Mesurer d'abord (PAN-041), fixer ensuite avec le premier client | Sans cible, impossible de juger si PostgreSQL seul suffit | PAN-041 |
| Q-09 | Brouillon de rapport réglementaire dans le MVP ? | Le reporter : sans juridiction choisie, aucun format n'est vérifiable | AT-10 l'exige, le périmètre MVP du cahier ne le cite pas | PAN-042 |
| Q-10 | Webhooks dans le MVP ? | Oui pour deux événements non confidentiels ([ADR-015](ADR-015-webhooks.md)) ; aucun événement AML | Parcours d'intégration complet sans interrogation répétée | PAN-043 |
| Q-15 | Pièces jointes : types, tailles, antivirus, intégrité | Liste blanche de types, taille bornée, empreinte à l'ajout, analyse antivirus avant consultation | Vecteur d'attaque et preuve d'investigation | PAN-032 |
| Q-16 | Sandbox client : tenant marqué dans la production ou déploiement séparé ? | Déploiement séparé, sans aucune donnée réelle, clés et identités distinctes | Une erreur de configuration ne doit jamais mélanger test et production | PAN-047 |
| Q-19 | Stockage des sessions du BFF | Sessions en base PostgreSQL (ex. Spring Session JDBC, dépendance à approuver) ; pas de Redis | Plusieurs instances API doivent partager les sessions | PAN-044 |
| Q-21 | Correspondance tenant ↔ Keycloak : un realm par tenant ou un realm partagé ? | Un realm par environnement ; appartenance au tenant tenue par PANOPTES ; fonction « Organizations » de Keycloak à évaluer (non vérifiée pendant cette mission) | Isolation des identités, montée en charge, administration | PAN-021 |
| Q-22 | Noms de domaine et URL publiques (API, jetons, console, documentation) | URL stables propres à PANOPTES, sans chemin Keycloak visible ; domaines `example` dans la documentation tant que rien n'est réservé | La documentation publique ne doit pas exposer l'outil interne | PAN-045 |
| Q-23 | MFA : rôles privilégiés seulement ou tous les utilisateurs ? | Tous les utilisateurs humains en production | Données financières et dossiers confidentiels | PAN-021 |
| Q-24 | Langues du produit et de la documentation externe | Français d'abord ; anglais ensuite ; identifiants techniques en anglais dès maintenant | Coût de traduction et choix du portail | PAN-049 |
| Q-26 | Authentification des intégrations : secret client, `private_key_jwt` ou mTLS | Secret client en sandbox ; `private_key_jwt` exigé en production | Un secret partagé fuit plus facilement qu'une clé privée | PAN-045 |

### 1.3 Expert requis (E)

| ID | Question | Recommandation | Pourquoi c'est important | Qui | Bloque |
|---|---|---|---|---|---|
| Q-01 | Nom définitif et disponibilité juridique | Vérifier avant toute communication externe | Rebaptiser coûte cher après publication | Direction, juridique | Publication |
| Q-02 | Secteur et juridiction pilotes | Choisir un couple unique | Sans lui, aucun scénario ni pack réglementaire n'est vérifiable | Product Owner | Pilote |
| Q-03 | Typologies et scénarios fraude / AML du MVP, paramètres, validateur | Atelier avec un expert ; règles de démonstration marquées fictives en attendant | PANOPTES ne doit inventer aucune règle | Expert métier, conformité | Contenu de PAN-014, PAN-028, PAN-040 |
| Q-07 | Hébergement, région, résidence des données, offre dédiée | Décider avec le premier client | Chiffrement, coffre de secrets, base dédiée | Direction, sécurité | Déploiement |
| Q-13 | Rétention, gel légal, suppression, face à un audit en ajout seul | Matrice juridique par catégorie de données | Obligations potentiellement contradictoires | Juridique | Pilote |
| Q-17 | Fournisseurs de sanctions, PPE, médias, taux de change | Après MVP ; taux de change dès qu'une conversion PANOPTES est requise | Données nominatives et licences | Direction | Après MVP |
| Q-18 | Une intégration machine peut-elle lire les résultats d'analyse ? | Résultats fraude : oui, avec une permission dédiée. Résultats AML : non par défaut (risque de divulgation) | Un système tiers pourrait révéler une surveillance AML au client concerné | Conformité, Product Owner | PAN-012 |
| Q-25 | Traitements nominatifs (KYC, filtrage sanctions) | Hors MVP ; module isolé, base légale documentée, accès audités | Données personnelles sensibles | Juridique, sécurité | Après MVP |

## 2. Hypothèses

| ID | Hypothèse | Statut |
|---|---|---|
| H-01 | Premier terrain d'essai : données synthétiques de type fintech / paiement | PROPOSÉ |
| H-02 | Aucune donnée réelle avant la phase pilote | PROPOSÉ |
| H-03 | Les volumes du MVP tiennent sur une instance PostgreSQL ; à mesurer (PAN-041) | PROPOSÉ |
| H-04 | Petite équipe : un seul déployable Java suffit | PROPOSÉ |
| H-05 | Chaque source fournit un identifiant de transaction stable | PROPOSÉ |
| H-06 | Les références de comptes et de clients arrivent déjà tokenisées (voir Q-14) | PROPOSÉ |
| H-07 | Mode dégradé : sans service Python, ingestion, règles, alertes et investigation continuent | PROPOSÉ |
| H-08 | Hébergement GitHub et CI GitHub Actions | PROPOSÉ |
| H-09 | Une alerte appartient à un seul domaine, fraude ou AML | PROPOSÉ |
| H-10 | Seules les devises ISO 4217 sont traitées ; crypto-actifs hors périmètre | PROPOSÉ |
| H-11 | Le tenant est l'unité d'isolation ; filiales et lignes d'activité sont un périmètre d'habilitation | PROPOSÉ |
| H-12 | Une intégration correspond à un seul système source d'un seul tenant | PROPOSÉ |

## 3. Incohérences relevées

Statut « traitée » : la proposition est intégrée aux documents, en attente de validation.

### 3.1 Entre les documents sources (mission précédente)

| ID | Constat | Traitement |
|---|---|---|
| C-01 | Nom « FCIP » (cahier des charges) contre « PANOPTES » | PANOPTES comme nom de travail (Q-01) |
| C-02 | Dossier des ADR : `docs/adr/` contre `docs/architecture/decisions/` | Remplacé par `docs/decisions/` (C-12) |
| C-03 | Ordre statistiques / investigation inversé entre workflow et cahier | Investigation d'abord |
| C-04 | AT-10 exige un brouillon de rapport absent du MVP | Q-09 |
| C-05 | AT-01 couvre les webhooks, absents du MVP | Q-10 |
| C-06 | Ingestion API seule ou API et batch | Les deux, API d'abord |
| C-07 | Ingestion planifiée avant l'isolation des tenants | Ordre inversé |
| C-08 | Aucun ticket d'authentification, de rôles ni d'audit | PAN-019, 021, 022 |
| C-09 | Champs canoniques incomplets (référence de paiement, provenance, conversion) | Ajoutés |
| C-10 | `direction`, `channel` et `country_code` ambigus ; liste de statuts ouverte | Résolu en partie par Transaction / TransactionLeg (C-15) ; reste Q-05 |
| C-11 | Nombre d'ADR annoncé incohérent | Registre unique |

### 3.2 Entre la mission de consolidation et l'existant

| ID | Constat | Traitement |
|---|---|---|
| C-12 | Nouvelle arborescence (`docs/0x-*.md`, `decisions/`, `backlog/`) contre celle de la mission précédente (`adr/`, `architecture/`, `data/`) | Nouvelle arborescence adoptée ; contenu migré, anciens fichiers supprimés |
| C-13 | Mission : « JUnit 5 ». Spring Boot 4 gère JUnit Jupiter 6 | JUnit 6 géré par Spring Boot ([ADR-018](ADR-018-socle-technologique.md)) |
| C-14 | Mission : Python 3.13.x, en maintenance sécurité seule depuis octobre 2026 | Python 3.14 recommandé |
| C-15 | Modèle à une ligne avec `direction` contre Transaction + TransactionLeg | TransactionLeg adopté ; sens relatif au compte observé |
| C-16 | ADR-008 laissait le fournisseur ouvert ; la mission oriente vers Keycloak | Keycloak recommandé, toujours PROPOSÉ |
| C-17 | Cahier §3.2 : référentiel de personnes avec attributs KYC. Mission : références pseudonymisées par défaut | MVP pseudonymisé seulement ; traitements nominatifs isolés et reportés (Q-25) |
| C-18 | Rôles de la mission (8) contre rôles du cahier §2 : pas de superviseur ; « ingénieur intégration » humain contre `INTEGRATION_SERVICE` machine | Correspondance dans [04](../04-securite.md#5-rôles-et-permissions) ; Q-20 |
| C-19 | 16 domaines fonctionnels demandés contre 15 modules proposés | Correspondance dans [03](../03-architecture.md#4-modules) ; aucun module créé sans contenu |
| C-20 | Webhooks à documenter, mais absents du MVP du cahier | Documentés PROPOSÉ ; Q-10 |
| C-21 | Statuts : ADR « Proposé / Accepté » contre PROPOSÉ / VALIDÉ / IMPLÉMENTÉ / REPORTÉ | Statuts de la mission ; REJETÉ et REMPLACÉ ajoutés pour le seul cycle de vie des ADR |
| C-22 | Workflow §2.1 sans agent documentation | Ajouté ([10](../10-developpement-agentique.md)) |
| C-23 | Mission : « Spring Security Resource Server ». Un BFF exige aussi le rôle de client OAuth côté serveur | Deux chaînes de sécurité dans la même application ([ADR-013](ADR-013-bff-navigateur.md)) |
| C-24 | Cahier §7 : `POST /v1/transactions/batch` et `POST /v1/webhook-endpoints` | Non repris dans le contrat proposé : l'import de fichiers reste à concevoir (PAN-023) ; webhooks gérés depuis la console au MVP |
