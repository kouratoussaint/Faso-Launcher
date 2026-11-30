# Licences et droits — audit de la phase 5

Audit réalisé sur le classpath `releaseRuntimeClasspath` (`./gradlew :app:dependencies`) et sur le
contenu du binaire release-équivalent (`aapt2 dump`, `unzip -l` de l'APK « benchmark », compilé avec
R8 comme la release). À refaire avant chaque version : toute nouvelle dépendance doit être ajoutée ici.

## Code de Faso Launcher
**GNU General Public License version 3** (`GPL-3.0-only`), choisie par le propriétaire le 29/11/2026
(ADR 0006). © 2026 FasoSoft. Texte complet : [`LICENSE`](../LICENSE), copie dans l'application
(`assets/licences/GPL-3.0.txt`, affichée dans À propos avec le copyright, l'absence de garantie et
l'emplacement du code source, comme l'exige l'article 5 d). Le texte provient du paquet Debian
`base-files` (identique à `gpl-3.0.txt` de la FSF, 35 149 octets, SHA-256 `3972dc97…fb36986`).

Conditions supplémentaires (article 7 b et e) : pas de droit sur les noms « Faso Launcher »,
« FasoSoft » ni sur le logo au titre du droit des marques ; une version modifiée redistribuée doit
porter un autre nom et un autre logo.

Compatibilité : les bibliothèques sous Apache 2.0 peuvent être intégrées dans un programme sous
GPL-3.0 ; les polices sous OFL 1.1 peuvent être distribuées avec lui en gardant leur propre licence.

## Bibliothèques incluses dans l'application

| Groupe Maven | Rôle | Licence |
|---|---|---|
| `androidx.*` (activity, annotation, appcompat-resources, arch.core, autofill, collection, compose.*, concurrent, core, customview, datastore, emoji2, graphics, interpolator, lifecycle, navigationevent, profileinstaller, room, savedstate, sqlite, startup, tracing, vectordrawable, versionedparcelable, window) | Interface, persistance, cycle de vie | Apache 2.0 |
| `org.jetbrains.kotlin`, `org.jetbrains.kotlinx` (coroutines, serialization) | Langage et bibliothèques Kotlin | Apache 2.0 |
| `org.jetbrains:annotations` | Annotations | Apache 2.0 |
| `com.squareup.okio` | E/S, tiré par DataStore | Apache 2.0 |
| `com.google.guava:listenablefuture` | Interface, tirée par AndroidX | Apache 2.0 |
| `org.jspecify` | Annotations de nullité | Apache 2.0 |

Aucune bibliothèque de publicité, d'analyse d'audience, de rapport de plantage ou de réseau
(la météo utilise `HttpsURLConnection` d'Android, sans dépendance ajoutée).

## Services en ligne facultatifs
| Service | Usage | Conditions |
|---|---|---|
| GitHub (`raw.githubusercontent.com`, dépôt du projet) | Packs téléchargés à la demande | Contenu du dossier `packs/` sous la licence du dépôt (GPL-3.0-only) ; conditions d'utilisation de GitHub |
| Open-Meteo (https://open-meteo.com) | Météo facultative, désactivée par défaut | API gratuite pour usage non commercial, sans clé, moins de 10 000 appels par jour ; données sous licence CC BY 4.0, attribution affichée dans Réglages > Météo et À propos |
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
| 3 fonds animés et leur vignette (`LiveScenes.kt`, `live_wallpaper_thumb.xml`) | Dessinés par le code (formes, dégradés), sans image externe | Originaux, sous la licence du dépôt. |
| 6 sons d'interface (`res/raw/faso_*.wav`) | Synthétisés par `tools/sounds/generate_sounds.py` (aucun échantillon externe) | Originaux, sous la licence du dépôt. |
| Collection documentaire, catalogue de citations | — | **Vides** dans la release 1.0 (accepté par le propriétaire le 29/11/2026) : aucune photo, citation ou archive sans source, contexte, date, licence et validation humaine. |
| Maquettes du kit | Références visuelles | Non publiées dans le dépôt ni dans l'application (droits non confirmés). |

Aucun sceau, emblème ou armoirie officiels n'est utilisé.
