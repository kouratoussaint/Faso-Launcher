# ADR 0011 — Gestes configurables de l'accueil

Date : 30/11/2026 — Statut : accepté

## Décision
- Gestes sur une zone vide de l'accueil : **glisser vers le haut** (défaut : tiroir), **glisser vers le
  bas** (défaut : recherche, tiroir ouvert clavier prêt), **toucher deux fois** (défaut : rien).
- Actions : rien, tiroir, recherche, modifier l'accueil, réglages de Faso Launcher, ouvrir une
  application choisie. Réglage dans Réglages > Écran d'accueil > Gestes ; inclus dans la sauvegarde
  (une application absente du téléphone de destination désactive le geste).
- **Exclus volontairement** : verrouiller l'écran (exigerait un service d'accessibilité détourné ou
  des droits d'administration) et ouvrir les notifications (API système cachée) — interdits par
  les règles du projet (CLAUDE.md).
- Codage stable (`GestureCodec`) ; valeur inconnue ou corrompue → action par défaut.

## Vérification
`GesturesTest` (3) et `GesturesFlowTest` sur émulateurs (glisser vers le bas → recherche avec
clavier ; double toucher → réglages ; geste désactivé sans effet).
