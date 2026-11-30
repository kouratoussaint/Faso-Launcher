# ADR 0009 — Packs téléchargeables

Date : 30/11/2026 — Statut : accepté

## Contexte
Feuille de route V2 : « téléchargements de packs ». Accord du propriétaire (29/11/2026) pour
l'usage d'Internet, fonctions désactivées par défaut. Architecture : « pas d'exécution de code
téléchargé », HTTPS, limites de taille.

## Décision
- Un pack est un **fichier de données** : pour l'instant, un pack d'icônes = 4 couleurs (fond haut,
  fond bas, liseré, glyphe) appliquées aux glyphes originaux de l'application. Aucun code, aucune image.
- Source unique : `packs/` du dépôt public, sur `main`, lue via `raw.githubusercontent.com`. Un pack
  y entre par PR relue (validation humaine) ; `tools/packs/build_index.py` valide et génère l'index.
- Intégrité et validation à l'installation : taille et SHA-256 identiques à l'index, identité et
  version cohérentes, identifiant `dl_…` (pas de collision avec les packs intégrés), chemins
  `icons/<nom>.json` uniquement (pas de traversée), couleurs opaques, contraste du glyphe ≥ 3:1,
  index ≤ 64 Ko et 50 packs, pack ≤ 16 Ko ; versions de schéma futures ignorées.
- Aucune requête avant l'appui sur « Afficher les packs disponibles ». Stockage dans le dossier
  privé (`files/packs`), écriture atomique ; rechargés au démarrage sans réseau ; suppression depuis
  l'écran Icônes (retour au pack par défaut si le pack supprimé était utilisé).
- Client HTTPS partagé avec la météo (`core/net`).
- Contenu initial : 3 packs originaux (Sahel, Karité, Nuit étoilée).

## Vérification
`PacksTest` (7, dont l'acceptation par l'application des fichiers réellement publiés) et
`PacksFlowTest` sur émulateurs : téléchargement réel au commit testé, installation, application,
accueil, suppression.

## Limites
Packs d'icônes seulement (pas encore de packs de fonds d'écran) ; un pack de sauvegarde restauré
sur un autre téléphone retombe sur le pack par défaut tant que le pack n'y est pas installé.
