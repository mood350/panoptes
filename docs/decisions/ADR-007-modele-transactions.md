# ADR-007 — Modèle canonique : Transaction et TransactionLeg

**Statut : PROPOSÉ** · 2026-12-05 · remplace la version à une ligne avec `direction` de la mission précédente (C-15)

## Contexte
Les sources (banque, Mobile Money, carte, transfert) décrivent les opérations différemment. Un champ `direction` sur la transaction n'a pas de sens sans compte de référence : un virement est sortant pour l'émetteur et entrant pour le bénéficiaire.

## Problème
Quel modèle commun représente toutes les opérations sans ambiguïté ni champ impossible à fournir ?

## Options
| Option | Pour | Contre |
|---|---|---|
| Une ligne avec émetteur, bénéficiaire et `direction` | Simple | `direction` ambigu ; frais et opérations multi-comptes mal représentés |
| **Transaction + TransactionLeg (jambes DEBIT / CREDIT)** | Sens défini par compte ; frais, change et opérations à un seul côté représentables | Une table de plus |
| Comptabilité en partie double stricte | Rigueur | Impose un équilibre que les sources ne fournissent pas toujours |

## Recommandation
Modèle détaillé : [05-donnees-et-transactions](../05-donnees-et-transactions.md).
- **Transaction** : l'opération globale (type, canal, statut, dates, références, liens).
- **TransactionLeg** : chaque mouvement sur un compte, `DEBIT` ou `CREDIT`, avec son montant et sa devise.
- « Entrant » ou « sortant » se calcule par rapport à un compte observé ; ce n'est jamais un attribut de la transaction.
- Pas d'équilibre obligatoire : un établissement peut ne voir qu'un côté.
- Versions immuables ; une correction crée une nouvelle version.
- Idempotence par `(tenant_id, source_system, idempotency_key)`, avec empreinte du contenu.
- Valeurs sources conservées à côté des valeurs canoniques ; une valeur sans correspondance validée part en quarantaine.

## Avantages
Sens sans ambiguïté, frais et change explicites, audit et rejeu possibles.

## Limites
Davantage de lignes stockées. Les intégrateurs doivent comprendre la notion de jambe : guide dédié ([docs-public/07](../../docs-public/07-modele-des-transactions.md)).

## Conséquences
Les caractéristiques comportementales se calculent par compte, à partir des jambes.

## Questions ouvertes
Q-05, Q-06, Q-13, Q-14.
