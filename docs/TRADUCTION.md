# Traduire Faso Launcher

Faso Launcher est livré en **français**. Les langues nationales (mooré `mos`, dioula `dyu`,
fulfulde `ff`…) et toute autre langue sont les bienvenues, à une condition : **aucune traduction
n'est livrée sans être complète et relue par au moins deux locuteurs natifs**. Les traductions
automatiques non relues sont refusées : un texte faux ou maladroit dans une langue nationale nuit
davantage qu'un texte en français.

## Pour les traducteurs (sans outil technique)
1. Un développeur produit le tableau : `python3 tools/i18n/i18n.py export mos traduction-mos.csv`.
2. Ouvrir le fichier dans un tableur (LibreOffice, Excel, Google Sheets) et remplir **uniquement** la
   colonne `traduction`. Les autres colonnes donnent le contexte :
   - `contexte` : section de l'écran et consignes ;
   - `francais` : texte d'origine ;
   - `variables_a_conserver` : `%1$s`, `%1$d`, `%d`… seront remplacés par un nom, un nombre :
     ils doivent figurer **tels quels** dans la traduction (leur place peut changer).
   - Les clés terminées par `#one`, `#other`… sont les formes du singulier et du pluriel.
3. Règles de style : phrases courtes (écrans de téléphone d'entrée de gamme, grandes polices) ;
   apostrophe typographique `’` ; vouvoiement ou forme de politesse habituelle de la langue ;
   ne pas traduire « Faso Launcher » ni « FasoSoft » ; conserver la mention d'indépendance
   (« Application indépendante et non officielle… ») avec le même sens exact.
4. Un second locuteur natif relit l'ensemble et signale ses corrections.

## Pour les développeurs
1. Importer : `python3 tools/i18n/i18n.py import mos traduction-mos.csv` (écrit
   `app/src/main/res/values-b+mos/strings.xml` et `app_locale_tag`).
2. Vérifier : `python3 tools/i18n/i18n.py check` (aussi exécuté par la CI : clés, variables,
   apostrophes, code de langue) et `python3 tools/i18n/i18n.py status` (avancement).
3. Ajouter la langue dans `app/src/main/res/xml/locales_config.xml` et dans `localeFilters`
   (`app/build.gradle.kts`, forme `b+mos`), puis compiler : le lint refuse une traduction incomplète
   (`MissingTranslation`).
4. PR mentionnant les deux relecteurs natifs ; capture des écrans principaux dans la langue.

## Ce qui est déjà prêt
- Tous les textes de l'interface sont dans `res/values/strings.xml` ; le test `PseudoLocaleTest`
  (pseudo-langue en-XA, version de débogage, Android 13+) échoue si un écran de réglages affiche un
  texte qui n'en vient pas, et l'allongement des textes y est visible.
- Le choix de la langue se fait dans les paramètres d'Android 13+ (« Langue de l'application »),
  à partir de `locales_config.xml`, dès qu'une seconde langue y figure.
- Les dates suivent la langue affichée si Android en connaît les noms de jours et de mois ; sinon
  elles restent en français (voir `AppLocale`), jamais en anglais par défaut.

## Limites connues
- Android n'affiche pas toujours le nom des langues peu répandues dans ses listes ; le code de langue
  peut apparaître à la place selon la version.
- Les écrans du système (choix du launcher par défaut, aperçu des fonds animés) restent dans la
  langue du téléphone.
