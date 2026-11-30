# ADR 0014 — Éditeur de thèmes personnalisés

Date : 30/11/2026 — Statut : accepté

## Décision
- Thèmes > « Créer un thème » : nom (24 caractères), couleur de fond, couleur d'accent (nuancier de la
  charte + teinte, saturation, luminosité), pack d'icônes. Aperçu en direct, contrastes affichés.
  « Enregistrer et appliquer » ; modification et suppression depuis la carte du thème.
- L'utilisateur ne choisit que **deux couleurs** ; tout le reste est **dérivé** pour garantir la
  lisibilité, quel que soit le choix :
  - texte ≥ 4,5:1 sur le fond et les surfaces (noir/blanc de la charte, sinon noir/blanc purs :
    l'un des deux atteint toujours ≥ 4,58:1) ; texte secondaire ≥ 4,5:1 ;
  - accent ≥ 3:1 sur le fond (composants et grands textes, WCAG 1.4.11) : s'il est trop pâle ou trop
    sombre, il est éclairci ou assombri sans changer de teinte, et l'écran l'indique ;
  - texte sur l'accent ≥ 4,5:1, couleur d'alerte ≥ 3:1.
  La propriété est vérifiée par un test sur un balayage de 219 fonds × 7 accents.
- Un thème personnalisé garde la même palette en mode clair et sombre (ses couleurs sont un choix
  explicite) et **ne change pas le fond d'écran**.
- Stockage : petit fichier JSON privé (`custom_themes.json`), écrit de façon atomique, **lu de façon
  synchrone au démarrage** (quelques centaines d'octets) pour que le thème actif s'affiche dès la
  première image ; fichier illisible ignoré. 12 thèmes au maximum.
- Sauvegarde : thèmes inclus dans le fichier (champ facultatif, compatible avec les anciennes
  sauvegardes) ; à la restauration ils sont validés (identifiant, nom, couleurs opaques, accent
  lisible, pack connu) et **ajoutés** aux thèmes existants, jamais à leur place.
- Suppression du thème actif : retour explicite au thème d'origine, fond inchangé.

## Vérification
`CustomThemesTest` (5) et `BackupCodecTest` (aller-retour, ancienne sauvegarde) ; `CustomThemeFlowTest`
sur émulateurs (création, ajustement de l'accent, application, fichier écrit, suppression).
