# 02 — Fonctionnement

Statut : PROPOSÉ · 2026-12-05. Décrit le comportement cible ; rien n'est implémenté.

## 1. Parcours d'une transaction

1. Le système de l'établissement obtient un jeton (Client Credentials) et envoie `POST /v1/transactions` avec un `Idempotency-Key`.
2. PANOPTES authentifie l'appelant. Le **tenant et le système source sont déduits de l'intégration enregistrée**, jamais du corps de la requête.
3. Validation du contrat. Si invalide : quarantaine motivée, réponse 422, aucune transaction créée.
4. Contrôle d'idempotence ([05 §6](05-donnees-et-transactions.md#6-idempotence-et-rejeu)).
5. Dans **une seule transaction de base** : écriture d'une version immuable, du journal d'ingestion et d'une tâche d'analyse. Réponse 202.
6. Un travailleur interne prend la tâche, calcule les caractéristiques et exécute les règles actives.
7. Les modules `fraud` et `aml` produisent leurs signaux séparément.
8. Création ou enrichissement idempotent d'une alerte par domaine.
9. Les analyses statistiques s'exécutent à part ; leur panne ne bloque pas les étapes 1 à 8.
10. Un analyste instruit l'alerte ; la décision humaine est tracée et auditée.
11. Si un webhook est configuré : événement `transaction.processed` (jamais d'événement AML).

```mermaid
sequenceDiagram
  autonumber
  participant S as Système de l'établissement
  participant A as API PANOPTES
  participant DB as PostgreSQL
  participant W as Travailleur interne
  participant P as Service Python
  S->>A: POST /v1/transactions (Bearer, Idempotency-Key)
  A->>A: Authentifier, déduire tenant et source, valider
  A->>DB: Version + journal + tâche (une transaction)
  A-->>S: 202 ACCEPTED
  W->>DB: Prendre la tâche (SKIP LOCKED)
  W->>W: Caractéristiques, règles, signaux fraude / AML
  W->>DB: Signaux, alertes, audit
  W-)P: Analyse statistique (si admissible)
  P--)W: Résultat, version de méthode, limites
  W->>DB: Signal statistique
  A-)S: Webhook transaction.processed (si configuré)
```

## 2. Parcours d'une alerte

Alerte créée → en file → affectée → en instruction → (escaladée / en attente) → clôturée avec décision motivée. Liste exacte des statuts : PAN-029. Toute transition porte un auteur, une date, une justification et un événement d'audit.

Une alerte appartient à un seul domaine, fraude ou AML (H-09). Un dossier peut regrouper plusieurs alertes, sous permissions.

## 3. Mode dégradé

| Composant indisponible | Effet | Comportement |
|---|---|---|
| Service Python | Pas d'analyse statistique | Ingestion, règles, alertes et investigation continuent. Analyses marquées « non exécutées » (`ANALYSIS_DEFERRED`), puis rejouées. Jamais présentées comme « sans signal ». |
| Fournisseur d'identité | Aucune nouvelle connexion ni jeton | Les jetons valides restent acceptés jusqu'à expiration ; pas de contournement |
| PostgreSQL | Aucune écriture | 503 ; le client réessaie avec la même clé d'idempotence |
| Destination de webhook | Événement non reçu | Nouvelles tentatives bornées, puis échec visible dans la console |

## 4. Données tardives et corrections

Proposition (Q-06) : chaque nouvelle version d'une transaction est réévaluée ; l'alerte existante est enrichie plutôt que dupliquée ; aucun signal n'est supprimé.
