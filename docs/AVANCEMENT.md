# Avancement et limites par phase

Chaque phase consigne : périmètre livré, commandes de vérification, résultats réellement observés,
limites connues et étape suivante.

## Phase 0 — Socle (branche `feature/phase-0-socle`)
**Livré** : projet Gradle (Kotlin DSL, version catalog, wrapper 9.6.1 vérifié), module `:app`,
manifeste HOME + activité de réglages distincte, palette/typographie de la charte, icône adaptative
dérivée du logo maître, polices OFL, workflow CI.

**Vérification locale** (JDK 21, bytecode 17) :
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:bundleRelease
```
Résultat observé : BUILD SUCCESSFUL ; 3 tests unitaires (contrastes WCAG de la charte) réussis ;
lint sans erreur ; APK debug et AAB release (2,2 Mo, non signé) produits.

**Limites** : écran HOME minimal (complété en phase 1). Aucun test sur appareil à ce stade.

## Phase 1 — HOME, onboarding, rôle, tiroir, recherche (branche `feature/phase-1-home`)
**Livré**
- `HomeActivity` (MAIN/HOME) affichée sur le fond d'écran système : horloge/date en temps réel
  (diffusion `TIME_TICK`, aucun sondage), dock initial résolu depuis les applications par défaut du
  système (téléphone, messages, navigateur, appareil photo), bouton d'accès au tiroir.
- Tiroir : applications réellement installées via `LauncherApps` (profils autorisés uniquement),
  tri A–Z (`Collator` français), index alphabétique, mise à jour automatique après
  installation/mise à jour/suppression (`LauncherApps.Callback`), états chargement/vide/erreur.
- Ouverture réelle (`LauncherApps.startMainActivity`, animation de révélation désactivée si les
  animations sont réduites), gestion des erreurs (application indisponible, profil verrouillé).
- Recherche locale insensible à la casse et aux accents (œ, æ…), classement préfixe > mot >
  initiales > contenu, touche Entrée = premier résultat, bouton d'effacement, état sans résultat.
- Appui long : infos système de l'application, désinstallation via la boîte de dialogue système
  (masquée pour les applications système) — distincte de tout « retrait ».
- Retour Accueil : le bouton Accueil ou Retour ferme le tiroir.
- `SettingsActivity` (MAIN/LAUNCHER) : écran de démarrage (API SplashScreen), bienvenue (F01) avec
  mention d'indépendance et choix Quitter, choix du launcher par défaut (F02) : `RoleManager`
  (Android 10+) via ActivityResult, écran système « Application d'accueil » sinon ; refus expliqué
  sans nouvelle demande automatique ; tableau de personnalisation (mode aperçu si non défini) ;
  « Launcher par défaut » ouvre l'écran système, ce qui permet de revenir au launcher précédent ;
  À propos (version, confidentialité, licences OFL consultables).
- Design system : boutons, barre supérieure, puces, champ de recherche, états vides, dialogue de
  confirmation, lignes de réglage ; glyphes vectoriels originaux ; motifs décoratifs dessinés en
  code (ruban, bande inspirée du Faso Dan Fani, horizon de savane) — aucune image générée.

**Vérification locale**
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
```
Résultat observé : BUILD SUCCESSFUL ; 20 tests JVM/Robolectric réussis (recherche ×8 dont
300 applications < 150 ms/requête, contrastes ×3, manifeste ×3, tiroir Compose ×4, activité HOME ×2) ;
lint sans erreur.

**Tests instrumentés (CI, émulateurs API 26 et 35)** : `LauncherFlowTest` — défini comme HOME,
tiroir, recherche « sett » → ouverture réelle de Paramètres → Accueil, recherche sans résultat,
onboarding, refus du rôle (API 29+). Les captures sont publiées en artefacts CI.

**Limites**
- Pas d'appareil physique disponible dans cet environnement : la validation sur appareil réel
  d'entrée de gamme et sur Galaxy S22 Ultra reste à faire.
- Dock non modifiable et pas de grille d'accueil dans cette phase (phase 2).
- Les profils professionnels en mode silencieux sont masqués (pas d'interface de réactivation).

## Phase 2 — Grille, dock, pages, dossiers, persistance (branche `feature/phase-2-grille`)
**Livré** (voir ADR 0002)
- Base Room versionnée (schéma exporté) ; disposition initiale au premier lancement : widget
  Horloge 4×2, applications par défaut du système sur les deux dernières lignes, dock.
- Accueil multi-pages (`HorizontalPager`), grille 4×5 par défaut, réglable 4–5 × 4–6 ; taille des
  icônes adaptée à la cellule ; indicateur de pages accessible.
- Glisser-déposer : déplacement sur cellule libre, entre pages (bord d'écran), vers/depuis le dock,
  création de dossier, ajout à un dossier, zones « Retirer » et « Désinstaller ».
- Menus d'élément : Ouvrir/Renommer (dossier), Déplacer, Retirer, Infos, Désinstaller.
- Dossiers : création, ouverture, renommage, retrait d'une application, dissolution automatique,
  suppression confirmée (« les applications restent installées »).
- Mode « Déplacer » sans glisser (TalkBack) ; appui long sur un vide : menu de l'accueil.
- Réglages de l'accueil : grille, taille d'icône, libellés, dock (4–5, bouton Applications),
  colonnes du tiroir, réduction des animations, réinitialisation confirmée.
- Nettoyage après désinstallation (en direct et au démarrage) ; raccourcis « indisponibles » signalés.

**Vérification locale**
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
```
Résultat observé : BUILD SUCCESSFUL, lint sans erreur ; 46 tests JVM/Robolectric réussis, dont
GridLogic ×8 (collisions, emplacement libre, réagencement), HomeLayoutRepository ×12 sur SQLite réel
(initialisation, collisions, dossiers, désinstallation `com.a_b`/`com.aXb`, applications désinstallées
hors exécution, dock, réagencement 5×6→4×5, pages, redimensionnement, **restauration après fermeture
et réouverture de la base**), DragState ×6 (résolution des cibles de dépôt).

**Tests instrumentés (CI)** : `HomeLayoutFlowTest` — ajout depuis le tiroir puis retrait, glisser
réel (appui long + déplacement injectés) créant un dossier, renommage, mode Déplacer, menu de
l'accueil et passage à 5 colonnes.

**Limites**
- Pas de redimensionnement interactif des widgets (poignées) : prévu avec les widgets Android (phase 4).
- Un dossier ne peut pas être placé dans un dossier (choix de simplicité).
- Les pages vides ne sont pas supprimées automatiquement (suppression via le menu de l'accueil).

## Phase 3 — Thèmes, packs d'icônes, galerie (branche `feature/phase-3-themes`)
**Livré** (voir ADR 0003) : navigation de personnalisation Accueil / Thèmes / Galerie / Réglages ;
5 thèmes avec aperçu, application atomique confirmée et retour au thème précédent ; 5 packs +
icônes du système, forme, taille, étiquettes ; 15 fonds originaux en 4 collections + archives vides ;
aperçu plein écran et application accueil/verrouillage/les deux ; import via le sélecteur photo ;
écran Apparence (mode clair/sombre, animations).

**Vérification locale**
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:bundleRelease
```
Résultat observé : BUILD SUCCESSFUL, lint sans erreur, **63 tests** réussis dont ThemeCatalog (contrastes
de toutes les palettes), IconPacks (contrastes des glyphes, association par rôle), WallpaperMath
(échantillonnage, recadrage, noms sûrs), WallpaperRendering avec rendu graphique natif (les 15 fonds
se dessinent, import réel d'une image, refus d'un fichier non image, application sur les deux écrans,
thème atomique et retour arrière). Deux défauts trouvés par ces tests et corrigés : jointures
semi-transparentes dans « Bandes tissées », contraste insuffisant du rouge sur fond sombre.

**Tests instrumentés (CI)** : `CustomizationFlowTest` — thème Prestige appliqué puis retour à
Original, fond appliqué sur les deux écrans, archives vides, pack Rouge puis icônes du système.

## Phase 4 — Widgets et catalogue facultatif (branche `feature/phase-4-widgets`)
**Livré** (voir ADR 0004) : sélecteur de widgets (Faso + applications installées avec aperçu),
widgets Date et Batterie, widget Citation facultatif, widgets Android hébergés (liaison, configuration,
taille, redimensionnement, retrait sans fuite, état indisponible), catalogue documentaire vide par
défaut avec validation stricte, recherche, filtres, favoris et lien vers la source.

**Vérification locale**
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:bundleRelease
```
Résultat observé : BUILD SUCCESSFUL, lint sans erreur, **73 tests** réussis (dont CatalogValidator ×6,
CatalogRepository ×2 sur les assets réels, WidgetSizing ×2). Le bundle de release ne contient que le
catalogue vide.

**Tests instrumentés (CI)** : `WidgetFlowTest` — widget Batterie ajouté puis redimensionné, widget
Android réel lié, affiché puis retiré avec identifiant libéré, catalogue (entrées vérifiées seulement,
favori).

**Correctif après CI** : les deux tests de widgets échouaient sur API 26 et 35. Cause réelle : la
page courante (horloge + applis par défaut) n'a pas de place 2×2, le widget était donc créé sur une
nouvelle page sans que l'accueil s'y rende — l'utilisateur ne voyait rien. L'accueil défile
maintenant vers la page où l'élément ajouté a été placé (widget ou appli).

**Limites** : pas de glisser-déposer garanti pour les widgets Android (déplacement via le menu
« Déplacer ») ; options de style des widgets internes (format, couleur, transparence) non
implémentées ; météo absente faute de source configurée.

## Phase 5 — Audit : accessibilité, performances, autorisations, licences (branche `feature/phase-5-audit`)
**Livré**
- `AccessibilityAuditTest` (instrumenté) : sur chaque écran (bienvenue, choix du rôle, tableau de
  bord, thèmes, galerie, icônes, apparence, réglages de l'accueil, à propos, catalogue, accueil,
  tiroir), tout élément cliquable doit avoir une cible ≥ 48 × 48 dp et un libellé lu par TalkBack.
- `PoliceAgrandieTest` : captures avec la police système à 200 %. Ce réglage étant global au
  téléphone, la CI exécute ce test dans un second passage, après tous les autres
  (annotation `@ModifieReglagesGlobaux`).
- Index alphabétique du tiroir refait : une seule bande tactile (glisser ou toucher), masquée pour
  TalkBack qui dispose déjà de la recherche — l'ancien index exposait 27 cibles de quelques dp.
- Variante `benchmark` (R8, non débogable, signée avec la clé de debug locale, suffixe
  `.benchmark`) et `tools/ci/measure.sh` : 5 démarrages à froid de l'accueil, mémoire PSS/RSS,
  et contrôle de l'activité de fond au repos (alarmes, verrous de réveil, tâches, services : 0 attendu).
  Résultats dans l'artefact `perf.txt` de chaque émulateur.
- Test de performance de la recherche (300 applications) : médiane observée **0,37 ms** par requête
  sur JVM, pour une cible de 150 ms.
- Audit des autorisations sur l'APK compilé par R8 (`aapt2 dump permissions`) :
  `SET_WALLPAPER`, `REQUEST_DELETE_PACKAGES` et la permission interne ajoutée par AndroidX pour les
  récepteurs non exportés. Ni Internet, ni `QUERY_ALL_PACKAGES`, ni accessibilité (déjà verrouillé
  par `ManifestTest`).
- Audit des licences : toutes les bibliothèques livrées sont sous Apache 2.0, polices sous OFL 1.1
  → [`docs/LICENCES.md`](LICENCES.md) ; texte À propos complété.
- Politique de confidentialité fidèle au binaire → [`docs/CONFIDENTIALITE.md`](CONFIDENTIALITE.md) (validée en phase 6).

**Défauts trouvés par l'audit et corrigés**
| Défaut | Constat | Correction |
|---|---|---|
| Plantage « Receiver not registered » | À la destruction de l'activité (recréation après changement de configuration : police, thème…), Android retirait les récepteurs horloge/batterie enregistrés sur l'activité, puis l'arrêt du flux les retirait une seconde fois → exception sur le fil principal | Récepteurs enregistrés sur le contexte applicatif, retrait sans exception (`SystemFlows`) |
| Cible tactile trop petite | Puces de choix à un caractère (« 5 » colonnes du tiroir) : 40 dp de large | Largeur minimale 48 dp ; état « sélectionné » annoncé par TalkBack (`selectable`) |
| Texte coupé à 200 % | « Faso Laun / cher » dans l'en-tête ; onglets « Accuei/l », « Réglag/es » | Marque en un seul texte sur une ligne, réduit si nécessaire ; idem pour les onglets |
| Index alphabétique | 27 cibles de quelques dp exposées à TalkBack | Une seule bande tactile, masquée pour TalkBack (la recherche reste accessible) |
| Appui long des widgets Android | Inaccessible à TalkBack et Switch Access | Passe par `performLongClick` (action d'accessibilité « appui long ») |

**Résultats CI** (run vert du commit `3e5442d`) : sur API 26 et 35, les 14 tests instrumentés
fonctionnels + `AccessibilityAuditTest` (3) réussis, puis `PoliceAgrandieTest` (1) réussi, soit 18.
Un run ultérieur a connu, sur API 35 uniquement, 13 échecs simultanés pendant que l'émulateur
rendait des images système de 2 à 6 s (fenêtre de l'accueil présente dans la hiérarchie mais non
dessinée) : instabilité de l'émulateur, le code testé étant identique au run vert.

**Mesures sur émulateurs de CI** (variante `benchmark`, R8, `am start -W`, médianes ; à titre
indicatif, voir les limites)

| | API 26 | API 35 |
|---|---|---|
| Accueil Faso, démarrage à froid | ≈ 2,7 s | ≈ 0,45 s |
| Idem après compilation guidée par profil | ≈ 2,7 s | ≈ 0,4 s |
| Étalon : Pixel Launcher (launcher de Google fourni avec l'image), à froid, mêmes conditions | ≈ 2,4 s | non mesuré (mesure invalide) |
| Écran Réglages Faso, à froid | ≈ 0,85 s | ≈ 0,9–1,2 s |
| Étalon : appli Paramètres du système, à froid | ≈ 0,6 s | ≈ 0,4 s |
| Mémoire de l'accueil au repos (PSS, selon les runs) | ≈ 38–41 Mo | ≈ 38–85 Mo |
| Alarmes, verrous de réveil, tâches, services | 0 | 0 |

Analyse du cas API 26 : la compilation ne change rien, donc le temps n'est pas passé à exécuter
notre code. Le journal du système montre ~2 s entre le lien du processus (`am_proc_bound`) et le
lancement de l'activité d'accueil (`am_restart_activity`), puis l'activité s'affiche en ~0,75 s
(« Displayed +745ms »). Mesuré dans les mêmes conditions, le Pixel Launcher de Google démarre en
≈ 2,4 s : ce délai est propre au lancement d'un écran d'accueil sur cet émulateur Android 8, et
Faso Launcher reste dans la même fourchette que le launcher de Google. Sur API 35, l'accueil Faso
démarre en ≈ 0,5 s. Piste d'amélioration, à profiler : l'écran Réglages démarre en ≈ 1 s sur API 35,
contre 0,4 s pour les Paramètres du système.

**Hors ligne** : l'application ne déclare pas la permission Internet ; Android lui interdit donc tout
accès réseau. Il n'existe pas de mode « en ligne » à tester.

**Batterie** : horloge et date sur `ACTION_TIME_TICK` (diffusion système chaque minute, uniquement
quand l'accueil est visible), batterie sur `ACTION_BATTERY_CHANGED` ; aucun service, alarme, tâche
planifiée ni verrou de réveil (contrôlé par `measure.sh`). Aucune consommation chiffrée n'est
annoncée : elle exige une mesure sur appareil réel.

**Vérification locale**
```
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleBenchmark :app:bundleRelease
```
Résultat observé : BUILD SUCCESSFUL, lint sans erreur, **75 tests** unitaires réussis.

**Limites**
- Aucun appareil physique n'a été disponible : pas de mesure sur téléphone d'entrée de gamme
  (2–3 Go de RAM), ni sur Samsung. Les chiffres de `perf.txt` viennent d'émulateurs x86_64 de CI à
  rendu logiciel et ne valent pas mesure réelle ; l'objectif « accueil froid < 2 s » est atteint sur
  API 35, pas sur l'émulateur API 26 où le launcher de Google ne l'atteint pas non plus. À confirmer
  sur matériel.
- Pas de Macrobenchmark ni de profil de référence (baseline profile) propre à l'application : seul le
  profil fourni par les bibliothèques AndroidX est embarqué.
- L'audit d'accessibilité automatique ne remplace pas un passage complet avec TalkBack et Switch
  Access par une personne ; les captures à 200 % demandent une revue visuelle.
- Le scénario d'endurance de 30 minutes sans ANR n'a pas été exécuté.

## Phase 6 — Version candidate 1.0.0-rc1 (branche `feature/phase-6-version-candidate`)
**Décisions du propriétaire (29/11/2026)**, consignées dans l'ADR 0005 : identifiant
`com.fasosoft.fasolauncher` ; icône monochrome, glyphes et décors validés ; catalogue documentaire
vide accepté pour la 1.0 ; politique de confidentialité validée ; clé de signature hors dépôt
(Play App Signing + secrets d'un environnement GitHub protégé). Licence du code : GPL-3.0 et contact
FasoSoft (contact@fasosoft.com), décidés ensuite (ADR 0006) : `LICENSE`, mentions légales et contact
dans À propos, documentation mise à jour.

**Livré**
- `applicationId = com.fasosoft.fasolauncher`, `versionName 1.0.0-rc1`, `versionCode 1` ; paquet
  interne du code inchangé.
- Signature de la release uniquement si les variables `FASO_UPLOAD_*` sont fournies.
- Workflow `.github/workflows/release.yml` : manuel, `main` seulement, environnement `release`
  approuvé par le propriétaire, sans cache, clé supprimée en fin de job ; contrôle des signatures, de
  l'identifiant, de la cible API, des autorisations et de l'absence de données de démonstration ;
  artefacts AAB, APK de test, `mapping.txt`, empreintes SHA-256.
- `tools/release/creer-cle-importation.sh` (à exécuter par le propriétaire, sur son ordinateur).
- [`docs/PUBLICATION.md`](PUBLICATION.md) : procédure pas à pas, liste de tests sur téléphone réel,
  exigences Google Play vérifiées le 29/11/2026 (cible API 36 ; test fermé 12 testeurs / 14 jours
  pour un compte personnel ; vérification des développeurs pour les APK hors Play).
- [`docs/FICHE_PLAY.md`](FICHE_PLAY.md) : projet de fiche, limité aux fonctions livrées, avec la
  mention d'indépendance obligatoire.

**Vérification locale** : chaîne de signature testée avec une clé jetable créée hors du dépôt puis
supprimée — APK vérifié par `apksigner`, AAB par `jarsigner`, `package: com.fasosoft.fasolauncher`,
`versionName 1.0.0-rc1`.

**Reste à faire par le propriétaire** : créer la clé et l'environnement `release` ; fusionner
les PR ; lancer le workflow ; tester sur téléphones réels ; captures et visuels de la fiche ;
démarches Play Console.

**Limites** : le workflow `release.yml` ne peut être exécuté qu'une fois fusionné dans `main` et les
secrets créés : il n'a donc pas encore tourné sur GitHub. Aucun envoi sur Google Play n'a été fait.

## Lot V2 — Sauvegarde locale de l'accueil (branche `feature/v2-sauvegarde`)
**Livré** (ADR 0007) : Réglages > « Sauvegarder l'accueil » et « Restaurer une sauvegarde » ;
fichier JSON versionné choisi par l'utilisateur ; restauration confirmée, transactionnelle, avec bilan ;
politique de confidentialité mise à jour.

**Vérification locale** : lint sans erreur, tests unitaires réussis dont `BackupCodecTest` (6) et
l'aller-retour en base ; `BackupFlowTest` (2) exécuté par la CI sur émulateurs.

**Limites** : les widgets d'autres applications, le fond d'écran et les images importées ne sont pas
sauvegardés ; pas de chiffrement du fichier (il ne contient ni mot de passe ni donnée de compte, mais
révèle la liste des applications placées sur l'accueil).

**Reste du lot V2** : gestes, rotation des fonds locaux, gestion fine des pages (hors ligne) ; météo
et téléchargement de packs (exigent l'accès à Internet : accord du propriétaire et mise à jour de la
politique de confidentialité nécessaires).

## Lot V2 — Météo facultative (branche `feature/v2-meteo`)
**Livré** (ADR 0008) : widget Météo et écran Réglages > Météo ; désactivée par défaut ; ville
recherchée par son nom (Open-Meteo), sans localisation ; actualisation horaire au plus, seulement
quand le widget est visible ; cache, erreurs affichées, effacement complet ; autorisation `INTERNET`
(HTTPS uniquement) ; politique de confidentialité, fiche Play, licences et À propos mis à jour.

**Vérification locale** : lint sans erreur, 90 tests unitaires réussis dont `WeatherTest` (6).
`WeatherFlowTest` exécuté par la CI sur émulateurs contre le vrai service.

**Limites** : pas d'alertes météo ; un seul lieu ; la ville n'est pas incluse dans la sauvegarde ;
la qualité des prévisions dépend d'Open-Meteo, sans garantie de service sur l'offre gratuite.

## Lot V2 — Packs téléchargeables (branche `feature/v2-packs`)
**Livré** (ADR 0009) : écran Réglages > Icônes > « Packs à télécharger » ; packs de données (couleurs)
publiés dans `packs/` du dépôt, vérifiés par empreinte SHA-256, format et contraste ; installation,
mise à jour, application et suppression ; 3 packs originaux (Sahel, Karité, Nuit étoilée) ; aucune
requête sans action de l'utilisateur ; politique de confidentialité, fiche Play et licences mises à jour.

**Vérification locale** : lint sans erreur, 97 tests unitaires réussis dont `PacksTest` (7).
`PacksFlowTest` exécuté par la CI sur émulateurs (téléchargement réel au commit de la PR).

**Limites** : packs d'icônes uniquement ; dépendance à la disponibilité de GitHub.

## Lot V2 — Animations, transitions et sons (branche `feature/v2-animations-sons`)
**Livré** (ADR 0010) : module de mouvement commun ; enfoncement des icônes ; dossiers et sélecteur de
widgets animés ; indicateur de pages animé ; entrée de l'accueil ; transitions des réglages ; 6 sons
originaux synthétisés, réglage « Sons de l'interface » respectant le mode silencieux/vibreur et les
« sons des touches » d'Android ; tout désactivable via « Réduire les animations ».

**Vérification locale** : lint sans erreur, 99 tests unitaires réussis dont `SoundsTest` (2).

**Limites** : rendu visuel et sonore non évalué sur téléphone réel ; pas de vibrations
personnalisées supplémentaires.

## Lot V2 — Gestes configurables (branche `feature/v2-gestes`)
**Livré** (ADR 0011) : glisser vers le haut / le bas et double toucher sur l'accueil, chacun réglable
(rien, tiroir, recherche, modifier l'accueil, réglages, application au choix) ; sauvegardés.

**Vérification locale** : lint sans erreur, 102 tests unitaires réussis dont `GesturesTest` (3).

**Limites** : pas de verrouillage de l'écran ni d'ouverture des notifications par geste (restrictions
Android respectées) ; pas de geste à deux doigts.

## Lot V2 — Changement automatique du fond (branche `feature/v2-rotation-fonds`)
**Livré** (ADR 0012) : fond suivant appliqué au retour sur l'accueil après 1 h, 6 h ou 24 h, depuis
toutes les illustrations, une collection ou les images importées ; verrouillage en option ; sans
activité en arrière-plan.

**Vérification locale** : lint sans erreur, 105 tests unitaires réussis dont `RotationPlanTest` (3).

**Limites** : le changement n'a lieu qu'au retour sur l'accueil (choix assumé, aucune tâche de fond) ;
réglages non inclus dans la sauvegarde.


## Lot V2 — Organisation des pages (branche `feature/v2-pages`)
**Livré** (ADR 0013) : « Organiser les pages » dans le menu de l'accueil ; miniatures ; déplacement
animé ; page principale utilisée par le bouton Accueil et à l'ouverture ; suppression confirmée d'une
page non vide (rien n'est désinstallé, widgets libérés).

**Vérification locale** : lint sans erreur, 106 tests unitaires réussis dont le nouveau test de
`HomeLayoutRepositoryTest` (pages). `PagesFlowTest` exécuté par la CI sur émulateurs.

**Limites** : pas de glisser-déposer des miniatures (boutons ← → accessibles à la place) ; la page
principale n'est pas exportée dans la sauvegarde (elle redevient la première après restauration).

Le lot V2 hors ligne (gestes, rotation des fonds, organisation des pages) est ainsi complet.

## Lot V3 — Éditeur de thèmes (branche `feature/v3-editeur-themes`)
**Livré** (ADR 0014) : création, modification et suppression de thèmes personnalisés (nom, fond,
accent, pack d'icônes) ; aperçu en direct ; lisibilité garantie par dérivation (texte ≥ 4,5:1, accent
≥ 3:1 ajusté automatiquement) ; thèmes inclus dans la sauvegarde ; filtre « Mes thèmes ».

**Vérification locale** : lint sans avertissement, 112 tests unitaires réussis dont `CustomThemesTest`
(5) et le nouveau test de `BackupCodecTest`. `CustomThemeFlowTest` exécuté par la CI sur émulateurs.

**Limites** : pas de choix de police ni de forme par thème (réglages séparés existants) ; pas de
partage d'un thème seul (il voyage dans la sauvegarde) ; la palette ne bascule pas en mode clair/sombre.

## Lot V3 — Fonds animés (branche `feature/v3-fonds-animes`)
**Livré** (ADR 0015) : 3 scènes animées originales (nuit étoilée, dunes, tissage), aperçus animés dans
Galerie > « Fonds animés », confirmation dans l'écran système ; 20 images/s au plus, seulement visible,
fixe en économie de batterie ou animations réduites ; rotation des fonds suspendue pendant l'usage.

**Vérification locale** : lint sans avertissement, 115 tests unitaires réussis dont
`LiveWallpaperTest` (3). `LiveWallpaperFlowTest` (2) exécuté par la CI sur émulateurs.

**Limites** : consommation réelle non mesurée sur téléphone ; pas de fond animé sur l'écran de
verrouillage géré séparément (dépend d'Android et du fabricant) ; pas de réglage de vitesse.

## Lot V3 — Packs de fonds d'écran (branche `feature/v3-packs-fonds`)
**Livré** (ADR 0016) : packs de fonds sous forme de recettes de données dessinées sur le téléphone
(5 styles), mêmes vérifications que les packs d'icônes ; packs « Harmattan » et « Hivernage » ;
filtre « Téléchargés » de la galerie ; inclusion dans le changement automatique ; suppression.

**Vérification locale** : lint sans avertissement, 119 tests unitaires réussis dont les nouveaux tests
de `PacksTest` et `RecipeArtTest` (2). `PacksFlowTest` (2) exécuté par la CI sur émulateurs.

**Limites** : pas de photographies (choix assumé : droits et volume) ; 5 styles seulement, un nouveau
style exige une nouvelle version de l'application.

## Lot V3 — Préparation des langues (branche `feature/v3-langues`)
**Livré** (ADR 0017, `docs/TRADUCTION.md`) : outil de traduction (export CSV pour traducteurs,
import, vérification exécutée par la CI), langue par application d'Android 13+, dates localisées
avec repli sur le français, pseudo-langues de test et `PseudoLocaleTest`.

**Non livré, volontairement** : aucune traduction en mooré, dioula ou fulfulde — elles exigent des
traducteurs et relecteurs natifs (deux par langue), à désigner par le propriétaire.

**Vérification locale** : lint sans avertissement, 120 tests unitaires réussis dont `AppLocaleTest` ;
aller-retour de l'outil sur une traduction factice (non livrée). `PseudoLocaleTest` exécuté par la CI.

## Refonte visuelle (branche `feature/refonte-visuelle`)
**Livré** (ADR 0018) : relief (icônes, tuiles, cartes), horloge vitrée dorée avec météo en cache,
dock vitré, collection « Faso » (4 illustrations originales), fond proposé à la fin de l'accueil,
réglages réorganisés selon la maquette 12 (bannière, 8 rubriques, sous-menus).

**En attente du propriétaire** : validation des citations proposées (sources fournies) ; photos du
capitaine avec source et droit d'usage s'il souhaite une collection « Hommage » photographique.

## Citations validées (branche `feature/citations-validees`)
**Livré** : 8 courtes citations publiques du capitaine Ibrahim Traoré (discours datés de 2023 à 2025),
chacune avec source HTTPS, date et contexte, **validées par le propriétaire le 30/11/2026** ; catalogue
de production alimenté ; widget Citation (facultatif, jamais placé d'office) redessiné en panneau
vitré avec auteur et source.

**Vérification** : `CatalogValidatorTest` (8 citations, aucun rejet, sourcées, courtes),
`CatalogRepositoryTest`, `WidgetFlowTest` (ajout du widget, citation du jour affichée avec son auteur).
