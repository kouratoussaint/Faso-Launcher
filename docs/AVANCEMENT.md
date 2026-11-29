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
