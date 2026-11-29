# Architecture Android
## Choix
Kotlin, Jetpack Compose + Android Views, MVVM, flux unidirectionnel, Coroutines/Flow, Room, DataStore, Coil. Gradle Kotlin DSL et version catalog. minSdk 26 (Android 8), compileSdk/targetSdk 36 au minimum proposé ; revalider exigences Play avant publication. JDK 17 comme base, adapter à l'AGP choisi. Choisir versions stables compatibles, documenter dans libs.versions.toml. Identifiant provisoire `org.fasolauncher.app` à confirmer avant première publication (ne pas prétendre posséder un domaine). Pas de backend MVP.

## Modules
`:app` (navigation, DI, HomeActivity), `:core:model`, `:core:data` (Room, DataStore), `:core:designsystem`, `:core:android` (API système), `:feature:home`, `:feature:drawer`, `:feature:customization`, `:feature:widgets`, `:feature:catalog`. Pour démarrage, packages dans un seul module acceptables ; extraire selon complexité. Domain use cases pour MoveItem, ApplyTheme, LaunchApp, RestoreLayout, SearchApps.

## Intégration système
- HomeActivity exported=true avec MAIN/HOME/DEFAULT ; activité de réglages distincte MAIN/LAUNCHER. Android 10+ : RoleManager.isRoleAvailable/isRoleHeld puis createRequestRoleIntent(ROLE_HOME) via ActivityResult ; avant API 29, ouvrir paramètres HOME. Gérer refus, OEM et changement de rôle.
- LauncherApps.getActivityList, startMainActivity et Callback ; identifiant stable componentName + user/profile accessible. Ne pas parcourir les profils non autorisés. Déclarer visibilité minimale via queries MAIN/LAUNCHER si nécessaire ; pas de QUERY_ALL_PACKAGES par défaut. Gérer exceptions, application désinstallée et profil indisponible.
- Home grid : coordonnées en cellules, drag/drop, validation collision et transaction DB, calcul selon insets et configuration écran. Rendre l'accueil immédiatement depuis cache ; actualiser en arrière-plan.
- AppWidgetHost/AppWidgetManager : allocation ID, bindAppWidgetIdIfAllowed puis ACTION_APPWIDGET_BIND si nécessaire, configuration fournisseur, AndroidView pour AppWidgetHostView, start/stopListening selon cycle de vie, deleteAppWidgetId en cas d'annulation/suppression. Prévoir redimensionnement et widgets indisponibles ; ne pas simuler leur fonctionnement.
- WallpaperManager.setBitmap avec SET_WALLPAPER ; distinguer FLAG_SYSTEM/FLAG_LOCK selon support ; ne pas lire le fond système sans API autorisée. Photo Picker ou SAF, décodage borné et copie locale consentie ; nettoyer fichiers obsolètes.
- Ne pas promettre animations système identiques à One UI : Recents/gestes OEM, verrouillage, contrôle Wi-Fi et notifications ont des limites. Ne pas implémenter écran de verrouillage substitutif ni demande d'accès aux notifications en MVP. Recherche contacts/fichiers/voix des maquettes hors MVP ; ne demander aucune permission correspondante.

## Données
Room : HomePage(id,order), HomeItem(id,pageId,type,component,userSerial,cellX,cellY,spanX,spanY,folderId,widgetId), Folder(id,title), FavoriteQuote(id), AssetRecord(id,type,path,license,sourceUrl,reviewState), Theme(id,wallpaperId,iconPackId,palette). Index pageId/folderId ; transactions pour mouvements ; migrations testées. DataStore : grille, pack, thème actif, préférences animations, langue, affichage des widgets. Ne pas synchroniser la liste d'applications. Cache images borné, échantillonnage à la résolution utile. Sauvegardes versionnées sans secrets ; revalider composants et rebinder widgets après restauration.

## Sécurité et réseau
Aucune permission INTERNET si build entièrement local ; météo ou téléchargement optionnels nécessitent réseau HTTPS, timeout et cache, pas de géolocalisation précise. Aucune télémétrie ni SDK publicitaire. Pas d'exécution de code téléchargé. Fichiers importés : limites de taille, MIME/décodage vérifiés, chemins internes et pas de traversal. Manifest minimal, exported explicite, intents vérifiés. CI sans secrets sur PR externes.
