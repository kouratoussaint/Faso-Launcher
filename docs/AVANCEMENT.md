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
