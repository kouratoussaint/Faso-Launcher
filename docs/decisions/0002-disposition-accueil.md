# ADR 0002 — Disposition de l'accueil (grille, dock, dossiers)

Date : 29/11/2026 — Statut : accepté

## Modèle de données (Room, version 1, schéma exporté dans `app/schemas/`)
- `home_pages(id, position)`.
- `home_items(id, container, type, pageId, folderId, component, userSerial, title, cellX, cellY, spanX, spanY, widgetId, widgetKind)`
  avec index sur `pageId`, `folderId` et `(component, userSerial)`.
- Conteneurs : bureau (`pageId` + cellule), dock (`cellX` = emplacement), dossier (`folderId` + rang).
- Types : application, dossier, widget interne, widget Android.
- **Écart assumé avec l'architecture** : la table `Folder(id, title)` est fusionnée dans `home_items`
  (un dossier est un élément de type FOLDER dont `title` est le nom). Cela supprime une jointure et
  garantit qu'un dossier et sa position sont modifiés dans la même ligne.
- Identifiant stable d'application : `component` (`paquet/classe`) + numéro de série du profil.

## Règles
- Toute opération est transactionnelle et validée par `GridLogic` (logique pure testée) :
  aucun chevauchement, aucun débordement. Une opération refusée ne modifie rien.
- Application déposée sur une application : dossier créé à la place de la cible ; sur un dossier :
  ajout. Un dossier réduit à une application est remplacé par celle-ci à la même place ; vide, il est
  supprimé. Un dossier ne peut pas contenir de dossier.
- « Retirer » ne désinstalle jamais. La désinstallation passe par la boîte de dialogue système,
  proposée séparément et masquée pour les applications système.
- Désinstallation d'un paquet (`LauncherApps.Callback.onPackageRemoved`) : raccourcis supprimés
  partout (bureau, dock, dossiers), dossiers réparés. Au démarrage, les raccourcis d'applications
  désinstallées pendant l'arrêt sont retirés ; si l'état est inconnu (profil verrouillé ou en pause),
  rien n'est supprimé et le raccourci s'affiche « indisponible ».
- Changement de grille (4–5 colonnes, 4–6 lignes) ou de dock (4–5) : réagencement sans perte ; ce qui
  ne tient plus est replacé, sinon déplacé vers une nouvelle page.

## Interaction
- Glisser-déposer : l'appui long sur un élément l'« arme » et ouvre son menu ; au-delà du seuil de
  mouvement, le glisser commence et le suivi est assuré par un gestionnaire racine en passe
  initiale, afin que le geste survive au changement de page (défilement en bord d'écran, page
  supplémentaire créée au dépôt).
- Accessibilité : chaque élément expose « Options » (appui long) à TalkBack ; le mode « Déplacer »
  transforme les cellules libres et emplacements de dock en boutons, sans glisser.
- Appui long sur un emplacement vide : menu de l'accueil (personnalisation, réglages, pages).
