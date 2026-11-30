# ADR 0017 — Préparation des langues nationales

Date : 30/11/2026 — Statut : accepté

## Contexte
La feuille de route prévoit des langues nationales. Aucune traduction relue par des locuteurs
natifs n'est disponible ; en produire une automatiquement exposerait les utilisateurs à des
erreurs de sens, y compris dans la mention d'indépendance.

## Décision
- **Aucune traduction n'est livrée** tant qu'elle n'est pas complète et relue par deux locuteurs
  natifs (procédure : `docs/TRADUCTION.md`). Le français reste la seule langue de la 1.x.
- Infrastructure livrée :
  - `tools/i18n/i18n.py` : export d'un tableau CSV pour traducteurs (contexte, variables à
    conserver), import vers `values-b+<code>`, vérification (clés, variables, apostrophes, code
    de langue) exécutée par la CI, avancement ;
  - `locales_config.xml` + `android:localeConfig` : langue par application d'Android 13+ ;
  - `app_locale_tag` et `AppLocale` : les dates suivent la langue affichée, avec repli sur le
    français (et non l'anglais) si Android ne connaît pas les noms de jours et de mois ;
    format de date localisé (`FormatStyle.FULL`) au lieu d'un motif français figé ;
  - pseudo-langues en-XA et ar-XB dans la version de débogage uniquement, et `PseudoLocaleTest`
    qui détecte tout texte affiché hors ressources.
- Le lint garde `MissingTranslation` en erreur : une traduction partielle ne peut pas être livrée.

## Vérification
`AppLocaleTest` (repli des dates) ; aller-retour export → import → vérification sur une traduction
factice (non livrée) ; `PseudoLocaleTest` sur l'émulateur API 35 (ignoré sur API 26, faute de langue
par application).
