# 01 — Présentation de PANOPTES

Statut du document : PROPOSÉ · 2026-12-05 · Aucun élément de ce document n'est implémenté.

## 1. Vision

PANOPTES est une plateforme SaaS B2B qui aide les équipes habilitées d'un établissement financier à :
- surveiller ses transactions ;
- repérer des signaux de fraude et des signaux AML (lutte contre le blanchiment) **à examiner** ;
- instruire ces signaux et documenter les décisions humaines.

PANOPTES **ne prouve aucune infraction** et **ne prend aucune décision réglementaire seul**. Une alerte est un élément à examiner, jamais une fraude confirmée ni une déclaration de soupçon.

Nom de travail : PANOPTES. Le cahier des charges emploie « FCIP » (C-01, Q-01).

## 2. Utilisateurs

| Utilisateur | Ce qu'il fait dans PANOPTES | Rôle technique ([04](04-securite.md#5-rôles-et-permissions)) |
|---|---|---|
| Analyste fraude | Instruit les alertes fraude | `FRAUD_ANALYST` |
| Analyste AML | Instruit les alertes AML, documente ses analyses | `AML_ANALYST` |
| Responsable conformité | Valide les règles AML, supervise les dossiers AML | `COMPLIANCE_OFFICER` |
| Administrateur de l'établissement | Gère utilisateurs, paramètres, intégrations | `TENANT_ADMIN`, `TENANT_OWNER` |
| Auditeur | Consulte, sans modifier, pendant une période limitée | `AUDITOR` |
| Équipe d'intégration de l'établissement | Branche ses systèmes sur l'API | `TENANT_ADMIN` (humain) ; `INTEGRATION_SERVICE` (machine) |
| Exploitant PANOPTES | Exploite la plateforme, sans accès au contenu des tenants | `PLATFORM_ADMIN` |

## 3. Périmètre du MVP (PROPOSÉ)

Cycle à prouver : **ingestion fiable → détection explicable → alerte → investigation → décision humaine documentée → audit**.

| Inclus | Exclu du MVP |
|---|---|
| Multi-tenant, utilisateurs, rôles, audit | Blocage automatique de transactions |
| Ingestion API (puis import de fichiers) avec idempotence et quarantaine | Déclaration réglementaire automatique |
| Modèle Transaction + TransactionLeg ([05](05-donnees-et-transactions.md)) | Décision réglementaire autonome |
| Règles déclaratives, versionnées, simulables | ML supervisé (XGBoost, LightGBM) |
| Évaluations fraude et AML séparées | Analyse de graphes, Neo4j |
| Statistiques descriptives ; entropie, ruptures, Benford et anomalies en mode expérimental | Traitements nominatifs : KYC, filtrage sanctions (Q-25) |
| Alertes, dossiers, notes, pièces, décisions | IA générative |
| Webhooks non confidentiels (si Q-10 confirmée) | Apprentissage entre tenants |
| Sandbox séparée et documentation d'intégration | Données réelles |

## 4. Couches de conformité

Trois couches séparées. Une couche inférieure ne présume jamais de la suivante.

| Couche | Contenu | Qui en répond |
|---|---|---|
| 1. Capacités techniques | Traçabilité, isolation, audit, explicabilité, séparation fraude / AML | PANOPTES (équipe produit) |
| 2. Paramétrage de l'établissement | Règles, seuils, scénarios, rétention, habilitations | L'établissement, avec ses experts |
| 3. Obligations réglementaires | Ce que la loi applicable exige de l'établissement | L'établissement et ses conseils juridiques |

PANOPTES ne fixe aucun seuil réglementaire et ne garantit pas la conformité d'un établissement.

## 5. Sources réglementaires

Toute information réglementaire citée dans la documentation doit indiquer : autorité, texte, date du texte, lien source, date de vérification. Sinon elle est marquée **« à valider par un professionnel »**.

| Autorité | Texte | Date | Source | Vérifié le |
|---|---|---|---|---|
| — | Aucune source réglementaire n'a été vérifiée pendant cette mission | — | — | — |

La juridiction pilote n'est pas choisie (Q-02). Aucune obligation n'est donc décrite ici.

## 6. Limites assumées

- Les données de démonstration sont synthétiques : aucune mesure de performance métier (taux de détection, faux positifs) n'en est tirée.
- Les règles de démonstration sont fictives tant qu'un expert ne les a pas validées (Q-03).
- Aucun score n'est présenté comme une probabilité sans calibration démontrée ([06](06-intelligence-artificielle.md#7-scores)).
- Les méthodes statistiques ne s'appliquent qu'aux populations admissibles et ne prouvent rien seules.

## 7. Documents liés

- Architecture : [03](03-architecture.md)
- Décisions : [decisions/](decisions/README.md)
- Questions ouvertes : [questions-ouvertes.md](decisions/questions-ouvertes.md)
- Documents sources (inchangés) : `Panoptes_Cahier_Des_Charges.docx`, `PANOPTES_Workflow_Code_Agentique_v1.0.md`
