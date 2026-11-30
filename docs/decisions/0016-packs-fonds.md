# ADR 0016 — Packs de fonds d'écran téléchargeables

Date : 30/11/2026 — Statut : accepté

## Contexte
Des fonds d'écran téléchargeables sous forme d'images poseraient trois problèmes : droits d'auteur
(chaque photo exige source, licence et validation), volume de données (coûteux pour les
utilisateurs aux forfaits limités) et rendu flou ou recadré selon l'écran.

## Décision
- Un pack de fonds est un fichier de **données** (même canal, mêmes contrôles que les packs
  d'icônes, ADR 0009) : chaque fond est une **recette** — un style connu de l'application
  (`gradient`, `waves`, `rays`, `rhombus`, `stars`) et 2 à 6 couleurs opaques. Le fond est dessiné
  sur le téléphone, à la taille exacte de l'écran. Aucun code, aucune image n'est téléchargé ;
  un pack de 5 fonds pèse environ 1 Ko.
- Validation stricte (application et `tools/packs/build_index.py`) : empreinte SHA-256 et taille de
  l'index, identifiant `dl_…`, 1 à 12 fonds, identifiants uniques, style connu de cette version,
  nombre de couleurs adapté au style ; une seule recette invalide refuse tout le pack. Un style
  inconnu (pack destiné à une version future) est refusé, jamais deviné. Les anciennes versions de
  l'application ignorent les entrées de type `wallpapers`.
- Les fonds installés apparaissent dans la galerie (filtre « Téléchargés », affiché seulement s'il y
  en a) et dans « Toutes les illustrations » du changement automatique. Suppression depuis l'écran
  des packs.
- Deux packs originaux publiés : « Harmattan » et « Hivernage » (5 fonds chacun, FasoSoft,
  GPL-3.0-only).

## Vérification
`PacksTest` (pack valide, 11 cas refusés, installation, rechargement, suppression, empreinte
falsifiée ; packs publiés du dépôt acceptés), `RecipeArtTest` (chaque style au minimum et au maximum
de couleurs) ; `PacksFlowTest` sur émulateurs : téléchargement réel au commit testé, galerie,
application réelle d'un fond, suppression.
