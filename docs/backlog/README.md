# Backlog PANOPTES

Statut : PROPOSÉ · 2026-12-05. Source de vérité des tickets. Ordre d'exécution : [09-roadmap](../09-roadmap.md), pas l'ordre des numéros. Traçabilité : [tracabilite.md](tracabilite.md). Modèle de fiche : [10 §3](../10-developpement-agentique.md#3-modèle-de-ticket).

**Valable pour tous les tickets :** Definition of Done de `AGENTS.md` ; données synthétiques ; tests exécutés et résultats rapportés ; contrats et documentation (interne et externe) à jour ; plan validé par un humain avant toute tâche métier, sécurité, données, migration, IA ou infrastructure. **Tout ticket qui expose une donnée métier** inclut un test d'accès croisé entre deux tenants.

Risque : É = élevé (revue sécurité distincte), M = moyen, F = faible.

## J0 — Cadrage

### PAN-001 — Initialiser le dépôt et les conventions
Dépend : — · Risque : F · Statut : PROPOSÉ
Périmètre : racine du dépôt, `.github/` · Tests : aucun secret détecté
- [ ] Dépôt Git initialisé, `main` protégée
- [ ] `.gitignore`, `.editorconfig`, `CONTRIBUTING.md`, `SECURITY.md`
- [ ] Documents sources rangés selon ADR-001 (déplacement approuvé)
- [ ] Aucun secret ni donnée réelle versionné

### PAN-002 — Vision et périmètre MVP
Dépend : 001 · Risque : M · Statut : PROPOSÉ
Périmètre : `docs/01-presentation.md` · Tests : relecture
- [ ] Inclus, exclus, hypothèses et critères de sortie validés
- [ ] C-01, C-03 à C-06 arbitrés
- [ ] Interdits (blocage, déclaration, décision autonomes) explicites
- [ ] Approbation du Product Owner

### PAN-003 — Glossaire et contextes métier
Dépend : 002 · Risque : M · Statut : PROPOSÉ
Périmètre : `docs/glossary.md`, `docs/03-architecture.md` · Tests : relecture
- [ ] Signal, évaluation, alerte, dossier, décision, déclaration, fraude confirmée et soupçon distingués
- [ ] Chaque module de [03 §4](../03-architecture.md#4-modules) a un périmètre sans recouvrement

### PAN-004 — Architecture et ADR
Dépend : 003 · Risque : M · Statut : PROPOSÉ
Périmètre : `docs/decisions/` · Tests : relecture
- [ ] Chaque ADR requis avant J1 passé à VALIDÉ, REJETÉ ou REPORTÉ par un humain nommé
- [ ] Alternatives et conséquences conservées

### PAN-005 — Contrat de transaction versionné
Dépend : 003 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-05, Q-14
Périmètre : `contracts/openapi/public/`, `contracts/examples/`, `docs/05-donnees-et-transactions.md` · Tests : contrat (exemples valides et invalides)
- [ ] Q-05 et Q-14 tranchées ; ADR-007 et ADR-017 VALIDÉ
- [ ] Transaction + TransactionLeg figés en version `1.0` ; forme canonique de l'empreinte définie
- [ ] Exemples synthétiques valides et invalides, chacun avec résultat attendu
- [ ] Cas : devises à 0, 2 et 3 décimales, frais, conversion, remboursement partiel, annulation, événement tardif
- [ ] Contrôles serveur hors schéma listés ([05 §4](../05-donnees-et-transactions.md#4-contraintes-vérifiées-par-le-serveur-au-delà-du-schéma))

### PAN-016 — Découverte métier (travail humain)
Dépend : 002 · Risque : É · Statut : PROPOSÉ · Répond à : Q-02, Q-03, Q-04, Q-06
Périmètre : `docs/` (scénarios validés) · Tests : —
- [ ] Secteur et juridiction pilotes choisis, ou report décidé par écrit
- [ ] Scénarios décrits avec domaine, données requises et expert validateur
- [ ] Aucun seuil ni règle rédigé par un agent sans source validée

### PAN-017 — Menaces et classification des données
Dépend : 004 · Risque : É · Statut : PROPOSÉ
Périmètre : `docs/04-securite.md` · Tests : relecture sécurité
- [ ] Actifs, frontières, menaces et contrôles, dont BFF, webhooks (SSRF, rejeu), injection de prompt, abus d'agents
- [ ] Classification des champs du contrat, dont `payment_reference` ; journaux autorisés et interdits
- [ ] Chaque menace élevée a un ticket ou un risque accepté

### PAN-018 — Stratégie de test
Dépend : 004 · Risque : M · Statut : PROPOSÉ
Périmètre : `docs/08-tests-et-qualite.md` · Tests : —
- [ ] Niveaux, outils, emplacements
- [ ] Modèle réutilisable de test d'isolation
- [ ] Seuils de couverture par module critique approuvés

### PAN-019 — Rôles, permissions et fournisseur d'identité
Dépend : 003 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-11, Q-20
Périmètre : `docs/04-securite.md`, ADR-008 · Tests : relecture sécurité
- [ ] Matrice rôles × permissions de [04 §5](../04-securite.md#5-rôles-et-permissions) validée, permissions AML et fraude séparées
- [ ] Supervision par domaine, accès exceptionnel, séparation auteur / approbateur définis
- [ ] ADR-008 VALIDÉ (Keycloak ou alternative)

## J1 — Bootstrap

### PAN-006 — Squelette Spring Boot modulaire
Dépend : 004 · Risque : M · Statut : PROPOSÉ
Périmètre : `services/api/` · Tests : unitaire, architecture
- [ ] Java 25, Spring Boot 4.2.x (ADR-018) ; démarre ; santé testée
- [ ] Test de frontières de modules capable d'échouer
- [ ] Versions verrouillées ; aucune logique métier

### PAN-007 — Squelette Python et contrat interne
Dépend : 004 · Risque : M · Statut : PROPOSÉ
Périmètre : `services/intelligence/`, `contracts/openapi/internal/` · Tests : unitaire, contrat
- [ ] Python 3.14, FastAPI version exacte ; santé testée
- [ ] Contrat interne initial ([07 §3](../07-api-et-integrations-internes.md#3-contrat-java--python)) versionné et testé
- [ ] Aucun pilote de base de données

### PAN-008 — Squelette React/TypeScript
Dépend : 004 · Risque : F · Statut : PROPOSÉ
Périmètre : `apps/web/` · Tests : Vitest, accessibilité de base
- [ ] Démarre ; test smoke ; typage strict
- [ ] Aucun secret ni jeton dans le bundle ou le stockage du navigateur

### PAN-009 — PostgreSQL et Compose local
Dépend : 006, 007, 008, 010 · Risque : M · Statut : PROPOSÉ
Périmètre : `infra/local/`, `.env.example` · Tests : intégration sur base jetable
- [ ] PostgreSQL 18 et Keycloak de développement ; un clone neuf démarre selon le README
- [ ] Rôles de base distincts (propriétaire / migration, application sans `BYPASSRLS`)
- [ ] Outil de migration approuvé, sans table métier

### PAN-010 — CI lint, build, tests
Dépend : 006, 007, 008 · Risque : M · Statut : PROPOSÉ
Périmètre : `.github/workflows/` · Tests : la CI elle-même
- [ ] Format, lint, compilation et tests des trois applications
- [ ] Échec bloquant la fusion, prouvé par un cas volontairement rouge non fusionné
- [ ] Permissions CI minimales

### PAN-046 — Contrôles documentaires en CI
Dépend : 010 · Risque : F · Statut : PROPOSÉ
Périmètre : `.github/workflows/`, script de vérification · Tests : la CI elle-même
- [ ] Liens internes, ancres, références ADR / Q / H / C / PAN vérifiés
- [ ] Contrat OpenAPI valide ; exemples JSON validés contre le schéma (valides et invalides)
- [ ] `docs-public/` : bandeau de statut présent, aucun terme interne interdit (liste tenue à jour)

### PAN-020 — Contrôles de sécurité en CI
Dépend : 009, 010 · Risque : É · Statut : PROPOSÉ
Périmètre : `.github/workflows/` · Tests : la CI elle-même
- [ ] Secrets, analyse statique, dépendances, licences, images, SBOM
- [ ] Politique d'exception documentée et nominative

## J2 — Socle isolé

### PAN-021 — Authentification API et contexte tenant
Dépend : 009, 017, 019 · Risque : É · Statut : PROPOSÉ · Décisions : Q-21, Q-23
Périmètre : modules `identity`, `tenancy` · Tests : autorisation, isolation
- [ ] Validation JWT complète ([04 §3](../04-securite.md#3-validation-des-jetons-et-sessions)) : signature, algorithme, `iss`, `aud`, `exp`, `nbf`, rotation JWKS ; chaque cas de refus testé
- [ ] Tenant déduit de l'intégration ou de l'appartenance enregistrée, jamais d'un claim seul ni d'un paramètre
- [ ] Permissions lues dans PANOPTES ; refus par défaut
- [ ] L'émetteur de test ne peut pas s'activer hors local et CI (testé)

### PAN-013 — Stockage et isolation tenant
Dépend : 009, 021 · Risque : É · Statut : PROPOSÉ · Décision : ADR-003
Périmètre : migrations, module `tenancy` · Tests : migration, isolation sous concurrence
- [ ] RLS activée et `FORCE` ; rôle applicatif sans contournement (testé)
- [ ] Lecture, écriture, mise à jour et référence croisées impossibles
- [ ] Contexte absent : aucune donnée ; aucune fuite de contexte par le pool
- [ ] Contrôle automatique échouant sur une table métier sans RLS

### PAN-022 — Socle d'audit
Dépend : 013 · Risque : É · Statut : PROPOSÉ
Périmètre : module `audit` · Tests : intégration, autorisation
- [ ] Ajout seul ; modification et suppression refusées au rôle applicatif
- [ ] Échec d'audit = échec de l'action
- [ ] Détection d'altération choisie et testée ; limites écrites

### PAN-024 — Référentiel parties et comptes (références opaques)
Dépend : 005, 013, 022 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-14
Périmètre : module `parties` · Tests : idempotence, isolation
- [ ] Références opaques uniquement ; aucun attribut nominatif (Q-25)
- [ ] Création et mise à jour idempotentes ; historique et provenance conservés

### PAN-044 — Connexion console par BFF
Dépend : 008, 021 · Risque : É · Statut : PROPOSÉ · Décisions : ADR-013, Q-19
Périmètre : modules `identity`, `apps/web/` · Tests : intégration, sécurité, Playwright
- [ ] Authorization Code + PKCE côté serveur ; aucun jeton dans le navigateur (testé)
- [ ] Cookie `HttpOnly`, `Secure`, `SameSite` ; CSRF ; CSP
- [ ] Rotation des refresh tokens ; expiration d'inactivité et maximale ; déconnexion locale, OIDC et back-channel
- [ ] MFA exigée selon Q-23

### PAN-045 — Intégrations machine et clients OAuth
Dépend : 021, 022 · Risque : É · Statut : PROPOSÉ · Décisions : Q-22, Q-26
Périmètre : module `integrations` · Tests : autorisation, isolation, audit
- [ ] Une intégration = un système source d'un tenant (H-12), scopes minimaux
- [ ] Création, rotation sans interruption et révocation du secret ou de la clé ; secret affiché une seule fois
- [ ] Toutes les opérations auditées ; révocation effective en 5 min au plus

### PAN-011 — Générateur de données synthétiques
Dépend : 005 · Risque : M · Statut : PROPOSÉ
Périmètre : `datasets/synthetic/` · Tests : reproductibilité
- [ ] Même graine et même version : même jeu ; manifeste
- [ ] Positifs, négatifs, limites, invalides, rejoués, tardifs ; au moins deux tenants
- [ ] Aucune donnée réelle ; scénarios marqués fictifs

### PAN-012 — Ingestion idempotente par API
Dépend : 005, 011, 013, 021, 022 · Risque : É · Statut : PROPOSÉ · Décisions : ADR-014, Q-06, Q-18
Périmètre : modules `ingestion`, `transactions` · Tests : contrat, idempotence, isolation
- [ ] Endpoints `/v1/transactions` conformes au contrat ; tests de contrat sur chaque code d'erreur
- [ ] Tableau [05 §6](../05-donnees-et-transactions.md#6-idempotence-et-rejeu) couvert, envois concurrents inclus
- [ ] Erreurs Problem Details ; quarantaine sans effet métier ni fuite
- [ ] Montant, devise et références préservés exactement ; taille bornée ; journaux sans contenu sensible

### PAN-023 — Import de fichiers CSV/JSON
Dépend : 012 · Risque : É · Statut : PROPOSÉ
Périmètre : module `ingestion` · Tests : idempotence, reprise
- [ ] Mode d'import défini (console ou API, C-24)
- [ ] Rapport d'erreurs ligne par ligne ; reprise sans doublon ; réimport sans effet
- [ ] Taille et format bornés ; contenu non fiable

## J3 — Détection déterministe

### PAN-025 — File de tâches persistée
Dépend : 012 · Risque : M · Statut : PROPOSÉ
Périmètre : module `jobs` · Tests : idempotence, panne
- [ ] Écriture atomique avec la donnée ; panne sans perte ; double livraison sans double effet
- [ ] Échecs définitifs visibles et rejouables ; tenant porté par chaque tâche

### PAN-026 — Caractéristiques sur fenêtres temporelles
Dépend : 024, 025 · Risque : É · Statut : PROPOSÉ
Périmètre : module `features` · Tests : non-régression
- [ ] Catalogue versionné, issu des seuls champs du contrat
- [ ] Bornes, devises (jamais additionnées sans conversion tracée), statuts annulés et tardifs testés
- [ ] Recalcul identique à données et versions identiques

### PAN-014 — Règles versionnées et motifs
Dépend : 022, 026 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-03 (contenu)
Périmètre : module `rules` · Tests : non-régression, rejeu
- [ ] Format déclaratif (ADR-011) ; entrée inconnue refusée ; aucune exécution de code
- [ ] Cycle de vie audité ; auteur ≠ approbateur ; version approuvée immuable
- [ ] Sortie : règle, version, valeurs, transactions, motif, données manquantes
- [ ] Aucun seuil en dur ; règles de démonstration marquées fictives

### PAN-027 — Simulation de règles sur historique
Dépend : 014 · Risque : M · Statut : PROPOSÉ
Périmètre : module `rules` · Tests : absence d'effet
- [ ] Aucun signal, alerte ni notification de production
- [ ] Résultat daté : période, version, volume examiné

### PAN-028 — Évaluations fraude et AML séparées
Dépend : 014, 019 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-04
Périmètre : modules `fraud`, `aml` · Tests : architecture, autorisation
- [ ] Aucune dépendance entre les deux modules (test)
- [ ] Signaux, paramètres et permissions distincts ; aucun score fusionné
- [ ] Aucun score numérique avant méthode validée ; jamais nommé probabilité

### PAN-015 — Première alerte et audit
Dépend : 014, 022, 028 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-04, Q-06
Périmètre : module `alerts` · Tests : rejeu, isolation
- [ ] Alerte avec motifs, sources, horodatage, versions, statut, domaine
- [ ] Rejeu sans alerte en double ; regroupement documenté
- [ ] `GET /v1/transactions/{id}/fraud-assessment` conforme au contrat ; aucun équivalent AML

## J4 — Investigation

### PAN-029 — Cycle de travail des alertes
Dépend : 015 · Risque : É · Statut : PROPOSÉ
Périmètre : module `alerts` · Tests : transitions, concurrence
- [ ] File, recherche, priorité, affectation, escalade, attente, clôture
- [ ] Transitions interdites refusées ; concurrence détectée ; justification et audit

### PAN-030 — Console analyste
Dépend : 008, 029, 044 · Risque : M · Statut : PROPOSÉ
Périmètre : `apps/web/` · Tests : Playwright, accessibilité
- [ ] Parcours cahier §4.2 ; faits, inférences et hypothèses distincts ; aucun libellé accusatoire
- [ ] Clavier, contrastes ; heure locale et UTC

### PAN-031 — Dossiers, notes et décisions
Dépend : 029, 030 · Risque : É · Statut : PROPOSÉ
Périmètre : module `cases` · Tests : autorisation, audit
- [ ] Dossier liant alertes, parties, transactions, décisions ; notes versionnées
- [ ] Permissions AML dédiées ; consultations sensibles auditées

### PAN-032 — Pièces justificatives
Dépend : 031 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-15, ADR-012
Périmètre : module `cases` · Tests : isolation, sécurité
- [ ] Empreinte, auteur, date ; types et tailles contrôlés ; antivirus
- [ ] Accès autorisé et audité ; accès croisé impossible, y compris par lien direct

### PAN-033 — Export générique de dossier
Dépend : 031, 032 · Risque : É · Statut : PROPOSÉ
Périmètre : module `cases` · Tests : autorisation
- [ ] Contenu limité aux permissions ; export audité ; aucune transmission externe
- [ ] Injection de formules neutralisée en CSV

## J5 — Statistiques

### PAN-034 — Passerelle Java ↔ Python et mode dégradé
Dépend : 007, 025, 026 · Risque : É · Statut : PROPOSÉ
Périmètre : module `analytics`, `services/intelligence/` · Tests : contrat, panne
- [ ] Contrat testé des deux côtés ; appel authentifié ; un tenant par requête
- [ ] Python arrêté : ingestion, règles, alertes fonctionnent ; `ANALYSIS_DEFERRED` puis rejeu

### PAN-035 — Cadre statistique, admissibilité, descriptif, comparaison de distributions
Dépend : 034 · Risque : É · Statut : PROPOSÉ
Périmètre : `services/intelligence/`, module `analytics` · Tests : mathématiques, non-régression
- [ ] Contrat de signal du cahier §3.7.1, persisté et reproductible
- [ ] « Non applicable » et « données insuffisantes » avec motif
- [ ] Critères d'admissibilité configurés et validés, aucun seuil universel en dur

### PAN-036 — Entropie et ruptures simples
Dépend : 035 · Risque : M · Statut : PROPOSÉ
Périmètre : `services/intelligence/` · Tests : mathématiques
- [ ] Variables validées par un humain ; méthodes et paramètres versionnés
- [ ] Limites affichées (catégories, échantillon, saisonnalité)

### PAN-037 — Benford expérimental
Dépend : 035 · Risque : É · Statut : PROPOSÉ
Périmètre : `services/intelligence/` · Tests : mathématiques, admissibilité
- [ ] Seulement sur ensembles admissibles ; segmenté par devise ; étiqueté expérimental
- [ ] Ne crée jamais seul une alerte

### PAN-038 — Détection d'anomalies expérimentale
Dépend : 035 · Risque : É · Statut : PROPOSÉ
Périmètre : `services/intelligence/` · Tests : stabilité, non-régression
- [ ] Méthode justifiée (Isolation Forest proposé) ; dépendance approuvée et compatible Python 3.14
- [ ] Score jamais présenté comme probabilité ; aucun apprentissage inter-tenant ; fiche de méthode

## J6 — Sortie du MVP

### PAN-039 — Tableau de suivi et qualité des données
Dépend : 029, 023 · Risque : M · Statut : PROPOSÉ
Périmètre : `apps/web/`, module `ingestion` · Tests : isolation
- [ ] Doublons, rejets, quarantaine, retards, files et alertes visibles par tenant
- [ ] Aucune métrique de performance métier issue de données synthétiques

### PAN-040 — Recette de bout en bout et tests adversariaux
Dépend : 023, 027, 031, 033, 035 · Risque : É · Statut : PROPOSÉ
Périmètre : tests · Tests : bout en bout, isolation, sécurité
- [ ] AT-01 à AT-13 : résultat exact ou écart accepté par écrit
- [ ] Isolation vérifiée sur API, recherche, fichiers, exports, tâches, webhooks, journaux
- [ ] Revue de sécurité indépendante

### PAN-041 — Charge, sauvegarde et reprise
Dépend : 040 · Risque : M · Statut : PROPOSÉ · Bloqué par : Q-08 (cibles)
Périmètre : tests de charge · Tests : charge, restauration
- [ ] Débit, latence p50/p95/p99, retard de file, temps de reprise mesurés
- [ ] Restauration testée ; verdict sur H-03 et les déclencheurs d'ADR-005

### PAN-047 — Environnement sandbox client
Dépend : 011, 012, 045 · Risque : É · Statut : PROPOSÉ · Bloqué par : Q-07, Q-16
Périmètre : `infra/` · Tests : isolation de l'environnement
- [ ] Déploiement séparé de la production ; identités, clés et données distinctes ; données synthétiques seulement
- [ ] Création d'une intégration sandbox en autonomie par `TENANT_ADMIN`

### PAN-048 — Tutoriels d'intégration testés
Dépend : 012, 047 · Risque : M · Statut : PROPOSÉ
Périmètre : `docs-public/`, exemples de code · Tests : exécution des exemples contre la sandbox en CI
- [ ] Exemples Java, Python, Node.js exécutés en CI ; marqués « TESTÉ » avec date et version
- [ ] Statuts des pages externes passés de PLANIFIÉ à BÊTA-SANDBOX seulement pour ce qui est déployé

### PAN-043 — Webhooks sortants (conditionnel)
Dépend : 025, 045 · Risque : É · Statut : PROPOSÉ, conditionnel · Bloqué par : Q-10, ADR-015
Périmètre : module `integrations` · Tests : sécurité, rejeu, isolation
- [ ] Signature HMAC-SHA256 et horodatage ; reprises bornées ; rotation du secret
- [ ] Destinations HTTPS validées contre SSRF ; aucun événement AML ni contenu confidentiel

### PAN-049 — Portail de documentation (conditionnel)
Dépend : 046 · Risque : F · Statut : PROPOSÉ, conditionnel · Bloqué par : ADR-016, Q-24
Périmètre : outil de portail · Tests : contrôles documentaires
- [ ] Portail généré depuis `docs-public/` et le contrat OpenAPI VALIDÉ
- [ ] Aucune publication sans approbation humaine

### PAN-042 — Brouillon de rapport réglementaire
Dépend : 033 · Risque : É · Statut : REPORTÉ · Bloqué par : Q-09
Périmètre : module `reporting` · Tests : autorisation
- [ ] Format validé par un spécialiste de la juridiction choisie
- [ ] Rédaction, revue, approbation ; aucune transmission externe
