# ADR 0010 — Animations, transitions et sons

Date : 30/11/2026 — Statut : accepté (demande du propriétaire)

## Animations et transitions
- Module `core/designsystem/Motion.kt` : `shouldReduceMotion` (réglage « Réduire les animations » OU
  animations d'Android désactivées), `LocalReduceMotion` fourni à toute l'interface par
  `FasoThemedContent`, durées courtes (180–260 ms) et ressorts amortis.
- Ajouts : enfoncement des icônes sous le doigt (ressort) ; ouverture/fermeture des dossiers et du
  sélecteur de widgets (zoom + fondu) ; indicateur de pages en pilule animée ; entrée de l'accueil
  (léger zoom) à chaque retour ; navigation des réglages (glissement + fondu, sens selon avance ou
  retour). Existant conservé : tiroir, défilement des pages, ouverture d'appli depuis l'icône.
- Avec « Réduire les animations » ou les animations système coupées : tout est instantané.

## Sons
- 6 sons courts **originaux**, synthétisés par `tools/sounds/generate_sounds.py` (notes percussives
  façon lame de bois sur une gamme pentatonique ; crête ≤ -6 dBFS ; ≤ 0,55 s ; 69 Ko au total).
- Événements : lancement d'appli (appui), ouverture/fermeture du tiroir et des dossiers, dépôt ou
  déplacement, retrait, réussite (thème, fond, sauvegarde, pack).
- Lecture par `SoundPool` sur le flux « sonification » du système (volume système, pas la musique).
- Règle (`SoundPolicy`) : un son ne joue que si le réglage « Sons de l'interface » est activé (par
  défaut), que les « sons des touches » d'Android sont activés et que le téléphone n'est ni en
  silencieux ni en vibreur. Réglage sauvegardé et restauré avec la sauvegarde.

## Vérification
`SoundsTest` (règle de lecture ; fichiers WAV bien formés, durées et crêtes bornées). Les tests sur
émulateur tournent animations désactivées (comportement « réduit » vérifié par l'ensemble des
parcours). Le rendu visuel et sonore réel reste à juger sur téléphone.
