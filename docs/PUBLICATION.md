# Procédure de publication — Faso Launcher

Ce document décrit les étapes à réaliser **par le propriétaire**. Aucune étape ne publie quoi que ce
soit automatiquement. Exigences Google Play vérifiées le 29/11/2026 (elles évoluent : revérifier
dans la Play Console au moment de publier).

## 1. Créer la clé d'importation (une seule fois, sur votre ordinateur)
```
sh tools/release/creer-cle-importation.sh
```
- keytool demande un mot de passe (le même sert pour la clé, format PKCS12) et le nom du titulaire.
- Gardez **deux copies hors ligne** du fichier `.jks` et du mot de passe. Ne le versionnez jamais
  (`.gitignore` exclut déjà `*.jks`, `*.keystore`, `*.p12`).

## 2. Préparer GitHub (une seule fois)
Dans le dépôt : **Settings > Environments > New environment** → `release`.
- **Required reviewers** : vous-même (chaque publication attendra votre approbation).
- **Deployment branches** : `main` uniquement.
- **Environment secrets** :
  | Secret | Valeur |
  |---|---|
  | `FASO_UPLOAD_KEYSTORE_BASE64` | sortie de `base64 -w0 faso-launcher-upload.jks` (Linux) ou `base64 -i …` (macOS) |
  | `FASO_UPLOAD_STORE_PASSWORD` | mot de passe choisi |
  | `FASO_UPLOAD_KEY_ALIAS` | `faso-launcher-upload` |
  | `FASO_UPLOAD_KEY_PASSWORD` | même mot de passe |

## 3. Fusionner et produire la version candidate
1. Fusionner les PR dans l'ordre (#1 → #7) dans `main`.
2. **Actions > Release > Run workflow** sur `main`, puis approuver le déploiement.
3. Télécharger l'artefact `faso-launcher-publication` : AAB (pour Google Play), APK de test,
   `mapping.txt`, `SHA256SUMS.txt`.

## 4. Tester sur de vrais téléphones (indispensable : jamais fait jusqu'ici)
Installer l'APK de test sur au moins un téléphone d'entrée de gamme (2–3 Go de RAM) et, si possible,
un Samsung récent. Liste de contrôle :
- choisir Faso Launcher comme écran d'accueil, puis **revenir au launcher précédent** ;
- tiroir, recherche, lancement d'applis, bouton Accueil ;
- ajout, déplacement, dossier, retrait d'une appli ; désinstallation d'une appli présente à l'accueil ;
- thème, fond d'écran (accueil et verrouillage), pack d'icônes ;
- widget Android réel, widgets Date et Batterie ;
- redémarrage du téléphone : la disposition est conservée ;
- TalkBack activé : parcours principal utilisable ; police système au maximum ;
- utilisation 30 minutes sans plantage ni blocage.

## 5. Google Play Console
1. **Compte développeur** : un compte *personnel* créé après le 13/11/2023 doit faire tester
   l'application en **test fermé par au moins 12 testeurs inscrits pendant 14 jours consécutifs**
   avant de pouvoir demander l'accès à la production. Un compte *organisation* n'y est pas soumis
   (il demande un numéro D-U-N-S).
2. **Créer l'application** : nom « Faso Launcher », langue par défaut français, application gratuite.
3. **Play App Signing** : accepter (activé par défaut pour les nouvelles applications) ; envoyer
   l'AAB signé avec la clé d'importation.
4. **Cible API** : les nouvelles applications doivent cibler Android 16 (API 36) — c'est le cas.
5. **Fiche** : textes de `docs/FICHE_PLAY.md` ; captures prises **dans l'application réelle**
   (pas les maquettes) ; icône 512 × 512 et image de présentation 1024 × 500 dérivées du logo
   maître sans le modifier.
6. **Contenu de l'application** :
   - Politique de confidentialité : URL publique de `docs/CONFIDENTIALITE.md` sur `main`
     (https://github.com/kouratoussaint/Faso-Launcher/blob/main/docs/CONFIDENTIALITE.md) ;
   - Coordonnées du développeur : FasoSoft, contact@fasosoft.com ;
   - Sécurité des données : aucune donnée collectée, aucune donnée partagée ;
   - Publicités : non ; Accès : aucun compte requis ;
   - Classification du contenu : questionnaire ; Public cible : à déclarer ;
   - Application gouvernementale : **non** (application indépendante et non officielle).
7. **Test interne** puis **test fermé** (12 testeurs / 14 jours si compte personnel), corrections,
   puis demande d'accès à la production.

## 6. Distribution hors Google Play (APK)
Google déploie la vérification des développeurs Android : depuis le 30/09/2026 dans quelques pays,
puis partout en 2027, une application installée hors Play sur un appareil certifié devra être
enregistrée par un développeur vérifié. Une application publiée via la Play Console y est
enregistrée ; pour distribuer l'APK ailleurs, enregistrer `com.fasosoft.fasolauncher` dans la
Play Console ou l'Android Developer Console.

## 7. Versions suivantes
Augmenter `versionCode` (et `versionName`) dans `app/build.gradle.kts` à chaque envoi, relancer le
workflow Release, mettre à jour `docs/CONFIDENTIALITE.md` si une fonction change les données traitées.
