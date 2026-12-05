# ADR-017 — Pseudonymisation des identifiants

**Statut : PROPOSÉ** · 2026-12-05 · oriente Q-14

## Contexte
PANOPTES analyse des comportements, pas des identités. Moins il détient de données nominatives, moins une fuite est grave.

## Problème
Comment PANOPTES reçoit-il des références stables sans données personnelles directes ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Données nominatives envoyées en clair | Aucun travail client | Exposition maximale. Rejeté par défaut |
| Hash simple (SHA-256 d'un nom ou d'un téléphone) | Facile | **Insuffisant** : un dictionnaire de numéros ou de noms retrouve la valeur |
| **Tokenisation ou HMAC à clé secrète, chez l'établissement** | PANOPTES ne détient ni la donnée ni la clé | L'établissement doit gérer une clé |
| Pseudonymisation par PANOPTES à l'ingestion | Moins de travail client | PANOPTES reçoit et détient la donnée et la clé |

## Recommandation
- Par défaut, l'établissement transmet des **références opaques et stables** : jeton issu d'un coffre de tokenisation, ou HMAC à clé secrète conservée par l'établissement.
- La même personne ou le même compte garde toujours la même référence ; une rotation de clé exige une table de correspondance fournie par l'établissement.
- PANOPTES ne peut pas réidentifier. Un enquêteur réidentifie dans les systèmes de son établissement.
- Les références sont propres à chaque établissement : aucune corrélation entre tenants n'est possible, ce qui est voulu.
- Les champs libres (`payment_reference`) peuvent contenir des données personnelles : facultatifs, classés sensibles, jamais journalisés.
- Les traitements nominatifs (KYC, filtrage sanctions et PPE) sont hors MVP. S'ils sont ajoutés : module isolé, base légale documentée, permissions dédiées, audit (Q-25).

## Avantages
Exposition réduite ; argument de confiance auprès des clients.

## Limites
Des données pseudonymisées restent des données personnelles au sens du RGPD lorsqu'il s'applique. Analyse juridique requise.

## Conséquences
Le guide d'intégration explique comment produire ces références ([docs-public/07](../../docs-public/07-modele-des-transactions.md#références-opaques)).
