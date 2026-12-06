# Exemples synthétiques — STATUT : PROPOSÉ

Exemples **illustratifs** et fictifs, non testés contre PANOPTES (l'API n'existe pas encore), liés au contrat [panoptes-api-v1.proposed.yaml](../openapi/public/panoptes-api-v1.proposed.yaml). Références, comptes, montants et établissements sont inventés ; `SYNTDEFFXXX` n'est pas un BIC réel.

| Fichier | Cas | Résultat attendu |
|---|---|---|
| `transactions/01-mobile-money-p2p-xof.json` | Transfert Mobile Money entre deux clients, devise sans décimale | 202 `ACCEPTED` |
| `transactions/02-virement-sortant-frais-eur.json` | Virement vers une autre banque, avec jambe de frais | 202 `ACCEPTED` |
| `transactions/03-remboursement-partiel-usd.json` | Remboursement partiel lié au paiement d'origine | 202 `ACCEPTED` |
| `transactions/04-depot-especes-tnd.json` | Dépôt d'espèces, une seule jambe, devise à 3 décimales | 202 `ACCEPTED` |
| `transactions/90-invalide-montant-et-date.json` | Montant numérique et date sans décalage horaire | 422 `VALIDATION_FAILED` ([problème attendu](problems/422-validation-failed.json)) |

Les fichiers `9x-*` doivent échouer à la validation du schéma, exactement sur les champs listés par leur problème attendu ; les autres doivent la réussir et être référencés par le contrat (`externalValue`). La CI le vérifie avec `tests/contracts/validate_contracts.py`, qui contrôle aussi la validité du contrat OpenAPI et des exemples de problème. Un nouvel exemple invalide doit être déclaré dans ce script avec son problème attendu.
