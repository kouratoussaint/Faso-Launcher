# ADR 0015 — Fonds d'écran animés

Date : 30/11/2026 — Statut : accepté

## Décision
- Service `FasoLiveWallpaper` (API `WallpaperService` d'Android) avec 3 scènes originales dessinées
  par le code : « Nuit étoilée », « Dunes au crépuscule », « Tissage » (losanges aux couleurs de la
  charte). Aucune image ni ressource tierce.
- **Choix explicite** : Galerie > « Fonds animés » montre un aperçu animé ; « Utiliser ce fond animé »
  ouvre l'aperçu **système**, où l'utilisateur confirme lui-même (aucune API cachée, aucune
  application forcée). Si le fond animé est déjà actif, changer de scène est immédiat.
- **Énergie** : 20 images/s au plus, uniquement quand le fond est visible ; une seule image fixe avec
  l'économiseur de batterie ou « Réduire les animations » (réglage de l'application ou d'Android) ;
  rendu matériel (`lockHardwareCanvas`) quand il existe ; aucune allocation par image ; parallaxe au
  défilement des pages par `onOffsetsChanged` (aucun calcul supplémentaire).
- Tant que le fond animé est actif, le changement automatique des fonds fixes (ADR 0012) est
  **suspendu** pour ne pas écraser un choix de l'utilisateur ; choisir une image dans la galerie
  revient à un fond fixe.

## Vérification
`LiveWallpaperTest` (politique d'animation, scènes, dessin sans erreur dans les cas limites) ;
`LiveWallpaperFlowTest` sur émulateurs : rendu réel de chaque scène (image variée, reproductible,
différente 7 s plus tard), choix d'une scène, ouverture de l'aperçu système sans application
implicite ; confirmation réelle et suspension de la rotation quand l'interface système est reconnue
(sinon le test est déclaré ignoré, jamais réussi).
