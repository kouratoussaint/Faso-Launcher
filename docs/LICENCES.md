# Licences et droits — audit de la phase 5

Audit réalisé sur le classpath `releaseRuntimeClasspath` (`./gradlew :app:dependencies`) et sur le
contenu du binaire release-équivalent (`aapt2 dump`, `unzip -l` de l'APK « benchmark », compilé avec
R8 comme la release). À refaire avant chaque version : toute nouvelle dépendance doit être ajoutée ici.

## Code de Faso Launcher
Licence **non choisie**. Proposition : Apache-2.0, à valider par le propriétaire du dépôt. Tant
qu'aucun fichier `LICENSE` n'est ajouté, tous droits réservés.

## Bibliothèques incluses dans l'application

| Groupe Maven | Rôle | Licence |
|---|---|---|
| `androidx.*` (activity, annotation, appcompat-resources, arch.core, autofill, collection, compose.*, concurrent, core, customview, datastore, emoji2, graphics, interpolator, lifecycle, navigationevent, profileinstaller, room, savedstate, sqlite, startup, tracing, vectordrawable, versionedparcelable, window) | Interface, persistance, cycle de vie | Apache 2.0 |
| `org.jetbrains.kotlin`, `org.jetbrains.kotlinx` (coroutines, serialization) | Langage et bibliothèques Kotlin | Apache 2.0 |
| `org.jetbrains:annotations` | Annotations | Apache 2.0 |
| `com.squareup.okio` | E/S, tiré par DataStore | Apache 2.0 |
| `com.google.guava:listenablefuture` | Interface, tirée par AndroidX | Apache 2.0 |
| `org.jspecify` | Annotations de nullité | Apache 2.0 |

Aucune bibliothèque de publicité, d'analyse d'audience, de rapport de plantage ou de réseau.
Les dépendances de test (JUnit EPL 1.0, Robolectric MIT, AndroidX Test Apache 2.0) ne sont pas
livrées dans l'application.

## Polices (intégrées, sous-ensemble latin)
| Police | Licence | Texte de licence |
|---|---|---|
| Manrope | SIL Open Font License 1.1 | `app/src/main/assets/licences/OFL-Manrope.txt` |
| Inter | SIL Open Font License 1.1 | `app/src/main/assets/licences/OFL-Inter.txt` |
| Space Grotesk | SIL Open Font License 1.1 | `app/src/main/assets/licences/OFL-SpaceGrotesk.txt` |

L'écran À propos de l'application rappelle ces licences et affiche le texte OFL complet.

## Ressources visuelles
| Ressource | Origine | Statut |
|---|---|---|
| Logo maître `design/logo_maitre.png` | Fourni par le propriétaire (kit) | Non modifié ; icônes dérivées par détourage et redimensionnement uniquement. Droits : propriétaire. |
| Icône monochrome (`ic_launcher_monochrome.xml`) | Simplification du logo dessinée pour l'icône thématique Android 13+ | Validée par le propriétaire le 29/11/2026. |
| Glyphes des packs d'icônes, décors (ruban, bande Dan Fani, étoile, horizon) | Dessinés dans le code de l'application | Originaux. Validés par le propriétaire le 29/11/2026. |
| 15 fonds d'écran | Générés par le code (`WallpaperArt.kt`) | Originaux, aucune image externe. |
| Collection documentaire, catalogue de citations | — | **Vides** dans la release 1.0 (accepté par le propriétaire le 29/11/2026) : aucune photo, citation ou archive sans source, contexte, date, licence et validation humaine. |
| Maquettes du kit | Références visuelles | Non publiées dans le dépôt ni dans l'application (droits non confirmés). |

Aucun sceau, emblème ou armoirie officiels n'est utilisé.
