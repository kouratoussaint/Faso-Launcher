# ADR 0018 — Refonte visuelle fidèle aux maquettes

Date : 30/11/2026 — Statut : accepté (demande du propriétaire : « éléments plats, réglages bizarres »)

## Décision
- **Relief** (`core/designsystem/Relief.kt`) : dégradés, reflet brillant, liseré lumineux et ombre
  portée pour les icônes des packs, les tuiles des réglages et les cartes ; panneau vitré à liseré
  or pour l'horloge et le dock ; or dégradé pour les chiffres. Aucune image, aucun flou en temps
  réel : coût constant, adapté aux téléphones d'entrée de gamme.
- **Horloge** (maquette 04) : panneau vitré, heure dorée, date, et météo en cache si l'utilisateur
  l'a activée (moins de 6 h, jamais de requête depuis l'horloge).
- **Collection « Faso »** : 4 illustrations originales dessinées par le code (paysage au couchant
  avec baobab, mosquée de terre de style soudano-sahélien, falaises, ruban aux couleurs du drapeau et
  pagne tissé ; drapeau au vent ; étoile dorée ; mosquée la nuit). Aucune personne représentée,
  aucun sceau ni emblème officiel. « Paysage du Faso » devient le fond du thème Faso Original et
  est proposé (jamais imposé) à la fin de l'accueil de bienvenue.
- **Réglages** (maquette 12) : bannière illustrée avec le logo maître, puis huit rubriques — Écran
  d'accueil, Tiroir d'applications, Gestes, Icônes, Widgets, Apparence, Sauvegarde et restauration,
  Informations ; sous-menus Widgets (ajout, météo, citations), Sauvegarde (enregistrer, restaurer),
  Informations (launcher par défaut, À propos).
- **Photos du capitaine** : non téléchargées par l'équipe (droits d'image inconnus, règle du projet) ;
  l'utilisateur peut importer ses propres photos (Galerie > Importer) ; une collection « Hommage »
  accueillera les photos fournies par le propriétaire avec source, date et droit d'usage.
- **Citations** : le widget existe ; il n'affiche que les citations vérifiées et validées par le
  propriétaire (source, date, contexte), jamais de citation inventée.

## Vérification
`FasoArtRenderTest` (rendu natif des 4 illustrations, images relues) ; tests instrumentés existants
mis à jour pour la nouvelle navigation des réglages ; captures de la CI relues à 320 dp.
