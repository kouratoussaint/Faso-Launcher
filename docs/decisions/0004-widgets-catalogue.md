# ADR 0004 — Widgets et catalogue documentaire facultatif

Date : 29/11/2026 — Statut : accepté

## Widgets internes
Horloge, Date et Batterie : Compose, mis à jour par diffusions système (`TIME_TICK`,
`DATE_CHANGED`, `BATTERY_CHANGED`) uniquement pendant l'affichage, sans sondage ni permission.
Redimensionnables par boutons (accessibles TalkBack). La météo n'est pas proposée : aucune source
n'est configurée (pas de permission INTERNET dans ce build).

## Widgets Android (AppWidgetHost)
- Hôte dédié (identifiant 0x0FA5), `startListening`/`stopListening` liés à `onStart`/`onStop`.
- Ajout : allocation d'identifiant → `bindAppWidgetIdIfAllowed`, sinon demande système
  `ACTION_APPWIDGET_BIND` → configuration par l'activité du fournisseur si elle est obligatoire
  (`WIDGET_FEATURE_CONFIGURATION_OPTIONAL` respecté) → placement. Tout refus ou annulation libère
  l'identifiant (`deleteAppWidgetId`).
- Taille : cellules cibles (Android 12+) sinon dimensions minimales du fournisseur, bornées à la
  grille ; redimensionnement limité par `resizeMode` et les tailles minimales.
- Retrait de l'accueil et réinitialisation libèrent les identifiants ; au démarrage, les identifiants
  alloués mais absents de l'accueil (arrêt du processus pendant une configuration) sont libérés.
- Fournisseur supprimé : état « Widget indisponible » avec retrait possible, jamais de simulation.
- Appui long sur un widget Android : détecté par la vue hôte (sans bloquer les boutons du widget),
  ouvre le menu (Déplacer, Redimensionner, Retirer).

## Catalogue documentaire (F12)
- Facultatif, consulté uniquement à l'initiative de l'utilisateur (Réglages → Collections
  documentaires, ou widget Citation ajouté volontairement). Aucune notification, aucun profilage.
- Schéma `docs/ressources/catalog.json` (version 1). Le validateur n'accepte que les entrées
  `verified` avec texte, auteur, titre de la source, lien HTTPS, date (AAAA[-MM[-JJ]]), contexte,
  licence et preuve de droits ; doublons, brouillons et entrées incomplètes sont exclus.
- **Mise à jour du 30/11/2026** : 8 citations sourcées, proposées par l'équipe et validées par le
  propriétaire, sont publiées (`docs/ressources/catalog.json`). Toute nouvelle entrée suit la même
  procédure (source, date, contexte, licence, validation humaine).
- **À l'origine, le catalogue livré était vide.** Des données de démonstration explicitement fictives et
  étiquetées « DÉMONSTRATION » existent uniquement dans `app/src/debug` pour tester l'affichage ;
  le bundle de release ne les contient pas (vérifié).
- Favoris stockés localement (Room).
