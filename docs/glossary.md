# Glossaire interne

Statut : PROPOSÉ · 2026-12-05. Termes métier en français, identifiants techniques en anglais.

| Terme | Définition |
|---|---|
| Alerte (`alert`) | Élément à examiner, rattaché à un seul domaine (fraude ou AML). Jamais une conclusion |
| AML | Lutte contre le blanchiment de capitaux et le financement du terrorisme |
| BFF | Backend for Frontend : le serveur détient les jetons ; le navigateur n'a qu'un cookie de session |
| Compte observé | Compte tenu par l'établissement émetteur (`account_scope = INTERNAL`) ; le sens d'une jambe est relatif à lui |
| Décision | Acte humain motivé, tracé, clôturant une instruction |
| Déclaration (de soupçon) | Acte réglementaire de l'établissement. PANOPTES ne l'effectue jamais seul |
| Dossier (`case`) | Investigation regroupant alertes, transactions, notes, pièces et décisions |
| Évaluation (`assessment`) | Synthèse des signaux d'une transaction pour un domaine |
| Fraude confirmée | Qualification humaine après instruction ; distincte d'une alerte |
| Idempotence | Propriété : renvoyer la même requête ne produit aucun effet supplémentaire |
| Intégration | Client machine d'un système source d'un tenant (H-12) |
| Jambe (`TransactionLeg`) | Mouvement sur un compte : `DEBIT` (sortie) ou `CREDIT` (entrée) |
| Module | Partie du monolithe Spring Boot avec ses tables et son interface publique |
| Population admissible | Ensemble de données qui remplit les conditions d'une méthode statistique |
| Quarantaine | Message rejeté conservé avec ses motifs, sans effet métier |
| Référence opaque | Identifiant produit par l'établissement, sans sens hors de chez lui (tokenisation ou HMAC à clé secrète) |
| RLS | Row-Level Security : filtrage des lignes par PostgreSQL selon le tenant courant |
| Score de priorité | Valeur de tri d'alertes ; n'est pas une probabilité sans calibration démontrée |
| Signal | Observation produite par une règle, une méthode ou un modèle, avec version et preuves |
| Tenant | Établissement client ; unité d'isolation des données |
| Transaction | Opération financière déclarée par une source, composée d'une ou plusieurs jambes, versionnée |
