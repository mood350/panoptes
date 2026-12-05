# Matrice de traçabilité

Statut : PROPOSÉ · 2026-12-05. Besoin → Fonctionnalité → Module → API / composant → Ticket → Critère → Test. Aucun élément n'est implémenté.

## 1. Critères d'acceptation du cahier (AT)

| Besoin | Fonctionnalité | Module | API / composant | Ticket | Critère | Test |
|---|---|---|---|---|---|---|
| AT-01 Isolation tenant | Isolation multi-couches | `tenancy`, tous | RLS, contexte tenant, `/v1/**` (404) | 013, 021, 032, 033, 040, 043 | Aucune lecture, écriture, export croisés | Accès croisé, pool concurrent, fichiers, webhooks |
| AT-02 Réingestion sans doublon | Idempotence | `ingestion` | `POST /v1/transactions`, `Idempotency-Key` | 012, 015, 023 | Ni double transaction ni double alerte | Rejeu, envois concurrents |
| AT-03 Devise, montant, référence, conversion | Contrat de transaction | `transactions` | `TransactionLeg.amount`, `fx` | 005, 012 | Montants exacts ; conversion avec taux, source, date | Contrat, exemples 01-04 et 90 |
| AT-04 Règles versionnées, simulation | Moteur de règles | `rules` | Console, règles déclaratives | 014, 027 | Simulation sans effet ; version immuable | Non-régression, absence d'effet |
| AT-05 Alerte explicable | Motifs et versions | `alerts`, `rules` | `fraud-assessment.reason_codes`, console | 014, 015 | Motifs, sources, horodatage, versions, statut | Intégration |
| AT-06 Parcours analyste | Investigation | `alerts`, `cases` | Console (BFF) | 029, 030, 031, 044 | Affecter, instruire, escalader, clôturer | Playwright |
| AT-07 Audit | Journal en ajout seul | `audit` | — | 022, 031, 032 | Changements sensibles et accès aux pièces audités | Intégration, autorisation |
| AT-08 Fraude et AML indépendants | Évaluations séparées | `fraud`, `aml` | — | 028 | Aucune dépendance ; aucun score fusionné | Architecture |
| AT-09 Mode dégradé | Résilience | `analytics`, `jobs` | `ANALYSIS_DEFERRED` | 034 | Règles actives sans Python | Panne simulée |
| AT-10 Brouillon de rapport | Reporting | `reporting` | — | 042 (REPORTÉ, Q-09) | Brouillon, aucune transmission | — |
| AT-11 Scénarios synthétiques | Générateur | — | `datasets/synthetic/` | 011, 040 | Positifs, négatifs, limites, non-régression | Reproductibilité |
| AT-12 Charge et reprise | Mesures | — | — | 041 (Q-08) | Débit, latence, retard, reprise mesurés | Charge, restauration |
| AT-13 Applicabilité statistique | Admissibilité | `analytics`, Python | Contrat interne | 035, 036, 037, 038 | « Non applicable » motivé ; reproductible | Mathématiques |

## 2. Besoins de la mission de consolidation

| Besoin | Fonctionnalité | Module | API / composant | Ticket | Critère | Test |
|---|---|---|---|---|---|---|
| Connexion humaine sans jeton dans le navigateur | BFF, PKCE, MFA | `identity` | `/bff/**` | 044 | Aucun jeton côté navigateur | Intégration, Playwright |
| Validation stricte des jetons | Resource server | `identity` | `/v1/**` | 021 | `iss`, `aud`, `exp`, `nbf`, JWKS testés | Autorisation |
| Tenant jamais pris d'un claim seul | Appartenance PANOPTES | `identity`, `tenancy` | — | 021 | Claim contradictoire rejeté | Autorisation |
| Intégration machine | Clients OAuth, rotation | `integrations` | Client Credentials | 045 | Rotation sans interruption, révocation | Autorisation, audit |
| Pseudonymisation | Références opaques | `parties` | `OpaqueRef` | 005, 024 | Aucun identifiant en clair | Contrat |
| Rôles séparés fraude / AML | Matrice de permissions | `identity` | — | 019, 028, 031 | Permissions AML dédiées | Autorisation |
| Notifications d'intégration | Webhooks signés | `integrations` | `transaction.processed`, `transaction.quarantined` | 043 | Signature, rejeu, SSRF | Sécurité |
| Sandbox séparée | Environnement de test | `infra` | Sandbox | 047 | Aucune donnée réelle | Isolation d'environnement |
| Documentation fiable | Contrôles, tutoriels testés, portail | — | `docs-public/` | 046, 048, 049 | Aucune fonction PROPOSÉ présentée comme disponible | Contrôles documentaires |
