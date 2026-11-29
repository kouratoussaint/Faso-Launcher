# Faso Launcher

**Le Faso au cœur de votre mobile.**

Launcher Android natif (écran d'accueil HOME) de personnalisation aux couleurs du Burkina Faso :
grille d'accueil, dock, tiroir d'applications, recherche, dossiers, widgets, thèmes, packs d'icônes
et fonds d'écran, avec un catalogue documentaire facultatif.

> Application indépendante et non officielle. Non affiliée au gouvernement du Burkina Faso ni à la Présidence.

- Gratuit, sans publicité, sans compte, sans traçage. Toutes les données restent sur l'appareil.
- Kotlin + Jetpack Compose, Android 8.0 (API 26) minimum, conçu pour les smartphones d'entrée de gamme.
- Le launcher reste entièrement utilisable sans les collections documentaires.

## État du projet

Développement par jalons (voir [`docs/specifications/08_roadmap.md`](docs/specifications/08_roadmap.md)).
Phases 0 à 5 développées, phase 6 (version candidate 1.0.0-rc1) préparée ; l'état réel, les
vérifications et les limites de chaque phase sont dans [`docs/AVANCEMENT.md`](docs/AVANCEMENT.md).
Identifiant de l'application : `com.fasosoft.fasolauncher`. Aucune version publique n'est publiée :
la signature et l'envoi sur Google Play sont réalisés par le propriétaire (voir
[`docs/PUBLICATION.md`](docs/PUBLICATION.md)).

## Documentation

| Document | Contenu |
|---|---|
| [`CLAUDE.md`](CLAUDE.md) | Règles permanentes du projet |
| [`docs/specifications/`](docs/specifications/) | Cahier des charges, architecture, charte, design system, roadmap, tests, publication |
| [`docs/maquettes/INDEX.md`](docs/maquettes/INDEX.md) | Index et arbitrages des maquettes (les images de référence ne sont pas publiées dans ce dépôt : droits non confirmés) |
| [`docs/decisions/`](docs/decisions/) | Décisions techniques (ADR) |
| [`docs/LICENCES.md`](docs/LICENCES.md) | Audit des licences des bibliothèques, polices et ressources |
| [`docs/CONFIDENTIALITE.md`](docs/CONFIDENTIALITE.md) | Politique de confidentialité (validée) |
| [`docs/PUBLICATION.md`](docs/PUBLICATION.md) | Procédure de signature et de publication (étapes du propriétaire) |
| [`docs/FICHE_PLAY.md`](docs/FICHE_PLAY.md) | Projet de fiche Google Play |
| [`docs/ressources/`](docs/ressources/) | Règles de droits des ressources, schéma du registre d'assets, catalogue documentaire (vide par défaut) |

## Licence

Faso Launcher est un logiciel libre distribué sous licence **GNU General Public License version 3**
(SPDX : `GPL-3.0-only`), texte complet dans [`LICENSE`](LICENSE). © 2026 FasoSoft.

Conditions supplémentaires (article 7 b et e de la GPL-3.0) : aucun droit n'est accordé sur les noms
« Faso Launcher » et « FasoSoft » ni sur le logo au titre du droit des marques. Une version modifiée
redistribuée doit porter un autre nom et un autre logo, et ne pas laisser croire qu'elle provient de
FasoSoft.

Les polices (SIL Open Font License 1.1) et les bibliothèques (Apache 2.0) conservent leurs propres
licences : voir [`docs/LICENCES.md`](docs/LICENCES.md). Contact : contact@fasosoft.com.
