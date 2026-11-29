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

**Limites** : pas de glisser-déposer garanti pour les widgets Android (déplacement via le menu
« Déplacer ») ; options de style des widgets internes (format, couleur, transparence) non
implémentées ; météo absente faute de source configurée.
