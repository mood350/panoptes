# 06 — Risk Intelligence Engine (règles, statistiques, ML)

Statut : PROPOSÉ · 2026-12-05. « Risk Intelligence » désigne l'ensemble `features` + `rules` + `analytics` + `fraud` + `aml` ([03 §4](03-architecture.md#4-modules)). Rien n'est implémenté. **Aucun seuil, poids ou paramètre n'est fixé ici** : ils viennent d'experts (Q-03) ou de validations documentées.

## 1. Principes

- Une sortie est un **signal à examiner**, jamais une preuve, une fraude confirmée ni un soupçon déclaré.
- Fraude et AML : objectifs, labels, signaux, paramètres et sorties séparés ([ADR-009](decisions/ADR-009-separation-fraude-aml.md)).
- Toute sortie est explicable : source, version de règle / méthode / modèle, variables utilisées, motifs, limites.
- Toute méthode statistique vérifie d'abord l'admissibilité de la population ; sinon « non applicable » ou « données insuffisantes », avec motif (AT-13).
- Aucun apprentissage ni comparaison entre tenants par défaut.

## 2. Moteur de règles

Règles déclaratives, versionnées, sans exécution de code ([ADR-011](decisions/ADR-011-moteur-de-regles.md)).

| Aspect | Proposition |
|---|---|
| Entrées | Champs du contrat et caractéristiques du catalogue `features` uniquement |
| Format | Document déclaratif validé par schéma (conditions, fenêtres, paramètres nommés) ; entrée inconnue refusée |
| Cycle de vie | Brouillon → en revue → approuvée (immuable) → active → retirée ; auteur ≠ approbateur |
| Domaine | Chaque règle appartient à `fraud` ou à `aml`, jamais aux deux |
| Simulation | Sur historique, sans aucun effet (PAN-027) |
| Sortie | Règle, version, valeurs observées, transactions, motif, données manquantes |
| Démonstration | Règles marquées **fictives** tant que Q-03 n'est pas tranchée |

## 3. Analyse comportementale

Comparer un client ou un compte à son propre historique et à des groupes comparables (caractéristiques sur fenêtres temporelles, PAN-026).

Limites : nouveaux clients sans historique, saisonnalité, changements légitimes (paie, déménagement), définition des groupes comparables à valider par un expert. Une fenêtre ne mélange jamais des devises sans conversion tracée.

## 4. Méthodes statistiques

Sept méthodes issues du cahier §3.7.1. Toutes produisent un signal au contrat du cahier (méthode et version, période, segmentation, taille d'échantillon, métrique observée et de référence, écart, test éventuel, applicabilité, qualité des données, preuves, avertissements). **Une p-value, une distance ou un score d'anomalie n'est jamais une probabilité de fraude ou de blanchiment.** Les tests répétés sur de nombreux clients exigent une correction des comparaisons multiples.

| Méthode | Principe | Données | Conditions d'admissibilité | Limites et biais | Tests | Présentation | MVP |
|---|---|---|---|---|---|---|---|
| Statistiques descriptives | Moyenne, médiane, quantiles, volumes, fréquences par fenêtre | Montants, comptes, intervalles | Fenêtres comparables, même devise | Sensibles aux valeurs extrêmes ; saisonnalité | Valeurs calculées indépendamment sur jeux connus | Valeur, référence, période | PROPOSÉ (PAN-035) |
| Loi de Benford | Fréquence du 1er chiffre comparée à log10(1 + 1/d) | Montants naturellement générés | Montants non plafonnés, non tarifés, non arrondis, plusieurs ordres de grandeur, échantillon suffisant, segmentation par devise | Ne s'applique pas à la plupart des montants de paiement de détail ; écart ≠ fraude | Distribution exacte sur données conformes ; refus sur données non admissibles | Graphique observé / attendu, avertissement « expérimental » | PROPOSÉ expérimental (PAN-037) |
| Entropie de Shannon | H = −Σ p log2 p ; diversité ou concentration | Contreparties, canaux, intervalles | Fenêtres et nombre de catégories comparables ; entropie normalisée si besoin | Dépend du nombre de catégories et de l'échantillon | Valeurs exactes sur distributions connues | Valeur, référence, variation | PROPOSÉ (PAN-036) |
| Loi de Zipf | Rang-fréquence f(r) ∝ 1/r^s | Contreparties, commerçants | Ajustement vérifié ; populations homogènes | Hypothèse non universelle | Ajustement sur données simulées | Exploratoire | REPORTÉ |
| Séquences et motifs numériques | Chiffres finaux, montants ronds, pas réguliers, répétitions | Montants, suites d'opérations | Exclure barèmes, prix fixes, frais, dénominations | Faux signaux nombreux sur montants tarifés | Motifs injectés dans des données synthétiques | Motif observé, fréquence, référence | REPORTÉ |
| Ruptures | Changement de niveau, fréquence, dispersion (CUSUM, EWMA, points de rupture) | Séries temporelles par entité | Historique suffisant ; saisonnalité traitée | Paie, événements commerciaux, changement de système source | Ruptures injectées ; absence de rupture sur série stable | Date de rupture, avant / après | PROPOSÉ simple (PAN-036) |
| Comparaison de distributions | KS, Wasserstein, Jensen-Shannon, PSI, chi carré selon la variable | Période courante contre historique ou groupe | Test adapté au type de variable ; effectifs suffisants | Significativité ≠ gravité ; taille d'échantillon | Distributions identiques et décalées connues | Mesure d'écart, test, taille | PROPOSÉ (PAN-035) |

## 5. Machine learning

Aucun modèle au MVP sauf une détection d'anomalies expérimentale (PAN-038). Dépendances ML ajoutées seulement avec leur ticket ([ADR-018](decisions/ADR-018-socle-technologique.md)).

| Méthode | Objectif | Entrées | Sorties | Avantages | Limites | Validation exigée | Statut |
|---|---|---|---|---|---|---|---|
| Isolation Forest | Repérer des points atypiques sans labels | Caractéristiques numériques versionnées | Score d'anomalie (rang, pas probabilité) | Pas de labels ; rapide | Atypique ≠ suspect ; sensible au choix des variables ; peu explicable | Stabilité, revue d'un échantillon par expert, taux d'alertes | PROPOSÉ expérimental |
| Autres non supervisés (clustering, autoencodeur) | Segmentation, anomalies | Idem | Groupe, distance | Découverte | Interprétation difficile | Idem | REPORTÉ |
| XGBoost | Classification supervisée fraude **ou** AML | Caractéristiques + labels validés | Score à calibrer | Performant sur données tabulaires | Exige labels fiables, représentatifs, juridiquement utilisables ; dérive | Validation temporelle hors échantillon, calibration, équité, explicabilité (ex. SHAP) | REPORTÉ |
| LightGBM | Idem | Idem | Idem | Rapide, gros volumes | Idem | Idem | REPORTÉ |

Labels : fraude confirmée et décisions AML sont des objectifs **distincts** ; une alerte clôturée n'est pas un label. Compatibilité de XGBoost / LightGBM avec Python 3.14 **non vérifiée**.

## 6. Graphes

Relations entre comptes et parties (bénéficiaires communs, circuits). Au MVP : aucune analyse de graphe. Prototype éventuel en SQL (requêtes récursives PostgreSQL). Neo4j **REPORTÉ** : déclencheur = requêtes de graphe multi-sauts nécessaires et trop lentes en PostgreSQL, mesurées.

## 7. Scores

- **Fraud Risk Score** et **AML Risk Score** sont distincts, jamais fusionnés.
- Au MVP : **aucun score numérique** tant que la méthode n'est pas validée (Q-04). La priorité d'une alerte découle de la sévérité configurée des règles déclenchées.
- Aucun poids inventé. Un score futur documentera sa méthode, ses entrées et sa validation.
- Un score n'est appelé probabilité qu'après calibration et validation démontrées. Sinon : « score de priorité », sans unité de probabilité.
- L'interface affiche les facteurs observés et les limites, sans libellé accusatoire.

## 8. Gouvernance des modèles

Avant tout modèle (module `models`, REPORTÉ) : ADR dédié ; fiche de modèle (objectif, domaine, données, période, labels, métriques, limites, biais) ; version immuable ; approbation par un responsable distinct de l'auteur ; surveillance de dérive ; procédure de désactivation ; reproductibilité (données, code, graine, versions) ; aucun entraînement inter-tenant sans accord écrit.
