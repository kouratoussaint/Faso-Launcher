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
| [`docs/CONFIDENTIALITE.md`](docs/CONFIDENTIALITE.md) | Politique de confidentialité (validée, contact à compléter) |
| [`docs/PUBLICATION.md`](docs/PUBLICATION.md) | Procédure de signature et de publication (étapes du propriétaire) |
| [`docs/FICHE_PLAY.md`](docs/FICHE_PLAY.md) | Projet de fiche Google Play |
| [`docs/ressources/`](docs/ressources/) | Règles de droits des ressources, schéma du registre d'assets, catalogue documentaire (vide par défaut) |

## Licence

La licence du code n'est pas encore choisie (proposition Apache-2.0 à valider par le propriétaire du dépôt).
Tant qu'aucune licence n'est ajoutée, tous droits réservés. Les licences des polices et ressources tierces
sont conservées à côté des fichiers concernés.
