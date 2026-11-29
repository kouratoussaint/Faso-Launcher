# ADR 0005 — Identifiant définitif, validations du propriétaire, signature de publication

Date : 29/11/2026 — Statut : accepté

## Décisions du propriétaire (29/11/2026)
| Sujet | Décision |
|---|---|
| Identifiant de l'application | `com.fasosoft.fasolauncher` |
| Icône monochrome, glyphes des packs d'icônes, décors dessinés | Validés |
| Catalogue documentaire | Accepté vide pour la version 1.0 ; tout ajout ultérieur suit les règles de `docs/ressources/` (source, contexte, date, licence, validation humaine) |
| Politique de confidentialité (`docs/CONFIDENTIALITE.md`) | Validée ; contact support à compléter |
| Conservation de la clé de signature | Hors dépôt : Play App Signing (clé finale chez Google) et clé d'importation dans les secrets d'un environnement GitHub protégé |
| Licence du code | En attente (explication demandée) — aucun fichier `LICENSE` ajouté |

## Identifiant
- `applicationId = "com.fasosoft.fasolauncher"`. Il ne pourra plus changer après la première
  publication sur Google Play. Variantes : `.debug` (développement), `.benchmark` (mesures CI).
- Le paquet interne du code (`namespace`, classes Kotlin) reste `org.fasolauncher.app` : il est
  indépendant de l'identifiant, invisible pour les utilisateurs et pour Google Play ; le renommer
  aurait modifié tous les fichiers sans bénéfice.
- L'application ne revendique aucun nom de domaine ; l'identifiant suit la convention de nommage
  inversé choisie par le propriétaire.

## Signature
- **Play App Signing** : Google génère et conserve la clé de signature de l'application.
- **Clé d'importation** (upload key) : créée par le propriétaire sur son ordinateur
  (`tools/release/creer-cle-importation.sh`), sauvegardée hors ligne, et déposée uniquement dans
  les secrets de l'environnement GitHub `release`.
- **Workflow `release.yml`** : déclenchement manuel, branche `main` uniquement, approbation du
  propriétaire (environnement protégé), sans cache Gradle, clé écrite dans `RUNNER_TEMP` puis
  supprimée. Contrôles : signature de l'APK et de l'AAB, identifiant, cible API, autorisations,
  absence de données de démonstration. Artefacts : AAB, APK de test, `mapping.txt`, empreintes SHA-256.
- Sans les variables `FASO_UPLOAD_*`, la release reste non signée : la CI ordinaire et les postes
  de développement ne voient jamais de clé.
- Vérifié localement le 29/11/2026 avec une clé jetable créée hors du dépôt puis supprimée :
  APK signé (`apksigner`), AAB signé (`jarsigner`), `package: com.fasosoft.fasolauncher`,
  `versionName 1.0.0-rc1`.

## Version
`versionCode 1`, `versionName 1.0.0-rc1` (version candidate). Chaque envoi sur Google Play exige un
`versionCode` supérieur au précédent.
