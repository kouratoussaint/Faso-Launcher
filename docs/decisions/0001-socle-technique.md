# ADR 0001 — Socle technique

Date : 29/11/2026 — Statut : accepté

## Contexte
Le dépôt `Faso-Launcher` était vide (créé le 29/11/2026, aucun commit). L'architecture
(docs/specifications/02_architecture.md) impose Kotlin, Compose, MVVM, Room, DataStore, minSdk 26,
compileSdk/targetSdk ≥ 36, JDK 17, Gradle Kotlin DSL et version catalog.

## Décisions
| Sujet | Choix | Justification |
|---|---|---|
| AGP | 9.5.3 | Dernière stable ; Kotlin intégré (pas de plugin `kotlin-android`). |
| Gradle | 9.6.1 (wrapper avec somme SHA-256) | Minimum requis par AGP 9.5 ; distribution vérifiée par checksum. |
| Kotlin / KSP | 2.4.21 / 2.3.14 | Dernières stables ; KSP2 (versions découplées de Kotlin). |
| compileSdk | 37.2 | `androidx.core 1.19` et Compose 1.13 exigent compileSdk ≥ 37.1. |
| targetSdk | 36 | Exigence Google Play depuis le 31/08/2026 (nouvelles apps et mises à jour). Passage à 37 après tests des changements de comportement Android 17. |
| minSdk | 26 | Cahier des charges (Android 8). |
| JDK | Bytecode Java 17 ; JDK 21 pour exécuter Gradle et les tests | Java 17 est la base du dossier ; Robolectric exige Java 21 pour émuler Android 16 (SDK 36). |
| Modules | Un seul module `:app`, paquets `core/*` et `feature/*` | Autorisé pour le démarrage ; compilation plus rapide sur machines modestes. Extraction en modules Gradle quand la complexité le justifiera. |
| Injection de dépendances | Manuelle (`AppContainer`) | Pas de Hilt/kapt : moins de temps de build et de code généré, démarrage plus léger. |
| Polices | Manrope, Inter, Space Grotesk (SIL OFL 1.1), sous-ensemble latin + latin étendu A | Charte graphique ; 260 Ko au lieu de 1,2 Mo. Aucune « Reserved Font Name » déclarée, le sous-ensemble est autorisé. Licences dans `app/src/main/assets/licences/`. |
| Icône | Icône adaptative : fond vert profond + logo maître (60 dp sur 108 dp) ; monochrome simplifiée vectorielle | Le logo maître n'est pas modifié (détourage des coins noirs et redimensionnement uniquement, `tools/generate_logo_assets.py`). La version monochrome est une proposition à valider. |
| Sauvegarde Android | `allowBackup=false` | Une restauration automatique restaurerait des identifiants de widgets invalides ; export/import manuel prévu (P1). |
| Variante debug | Suffixe `.debug` | Permet d'installer une version de test à côté d'une version de release. |

## CI
Workflow fourni par le kit, avec actions épinglées par SHA, validation du wrapper Gradle et
publication des rapports lint/tests. Le AAB de release est construit non signé ; aucune clé n'est
dans le dépôt.

## Conséquences
- Les montées de version passent par une PR dédiée.
- En local (bac à sable de développement), un script d'initialisation Gradle hors dépôt utilise le
  miroir Google de Maven Central, Maven Central limitant les téléchargements volumineux.
