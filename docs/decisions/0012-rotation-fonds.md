# ADR 0012 — Changement automatique du fond d'écran

Date : 30/11/2026 — Statut : accepté

## Décision
- Galerie > « Changement automatique » : activation, source (toutes les illustrations, une collection,
  ou les images importées), fréquence (1 h, 6 h, 24 h), écran de verrouillage en option,
  « Changer maintenant ».
- **Aucun travail en arrière-plan** (ni alarme, ni tâche planifiée, ni service) : l'échéance est
  vérifiée quand l'accueil redevient visible (`HomeActivity.onStart`). Fond suivant dans un ordre
  stable avec retour au début ; une heure du téléphone reculée rend l'échéance due.
- Réglages dans un DataStore dédié (`wallpaper_rotation`), non inclus dans la sauvegarde.

## Vérification
`RotationPlanTest` (3) et `RotationFlowTest` sur émulateurs (changement réel au retour sur l'accueil
après l'échéance, aucun changement avant ; « Changer maintenant »).
