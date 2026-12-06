# Avis relatifs aux composants tiers

PANOPTES est distribué sous [licence MIT](LICENSE). Cette licence s'applique au code et aux documents écrits pour PANOPTES. **Elle ne remplace ni ne modifie les licences des composants tiers**, qui restent soumis à leurs propres conditions.

## Inventaire

État de cette version : **aucun composant logiciel tiers n'est inclus ni redistribué.** Il n'y a ni code applicatif, ni fichier de dépendances, ni bibliothèque incluse.

| Élément | Provenance | Remarque |
|---|---|---|
| Exemples de code dans `docs-public/09-exemples-de-code.md` | Rédigés pour PANOPTES | Utilisent les bibliothèques standard de Java, Node.js et Python, et la bibliothèque `requests` (non incluse) |
| Contrat OpenAPI (`contracts/`) | Rédigé pour PANOPTES | Suit le format de la spécification OpenAPI 3.1 ; aucun texte de la spécification n'est copié |
| Références aux RFC (OAuth 2.0, Problem Details, etc.) | IETF | Citées, non reproduites |

## Contrôle à chaque ajout de dépendance

Avant d'ajouter une dépendance, la pull request indique :

| Point | Question |
|---|---|
| Licence | Quelle licence (identifiant SPDX) ? Est-elle compatible avec une distribution sous MIT ? |
| Redistribution | Le composant est-il seulement utilisé pour construire ou tester, ou redistribué dans une image ou un paquet ? |
| Attribution | Faut-il reproduire un avis de copyright, un fichier `NOTICE` ou le texte de la licence ? |
| Vulnérabilités | Des vulnérabilités connues touchent-elles la version choisie ? |
| Version | La version exacte est-elle verrouillée ? |

Une licence à fort copyleft (par exemple GPL ou AGPL), une licence non standard ou l'absence de licence demande une décision explicite des mainteneurs avant tout ajout.

## SBOM (CycloneDX)

Une nomenclature logicielle (SBOM) au format **CycloneDX** sera produite par la CI dès que du code existera, pour chaque composant :
- Java : greffon CycloneDX pour Maven ;
- Python : outil CycloneDX pour Python, à partir des dépendances verrouillées ;
- console web : outil CycloneDX pour npm, à partir du fichier de verrouillage.

Les SBOM seront publiées avec chaque version. Ce fichier sera alors complété à partir d'elles, avec, pour chaque composant redistribué : nom, version, licence, avis de copyright et texte de licence lorsque la licence l'exige. Les outils exacts et leurs versions seront fixés lors de l'initialisation de la CI.
