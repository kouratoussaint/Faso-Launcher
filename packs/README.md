# Packs téléchargeables de Faso Launcher

Ce dossier est la **seule source** des packs que l'application propose au téléchargement
(Réglages > Icônes > « Packs à télécharger »). L'application lit
`https://raw.githubusercontent.com/kouratoussaint/Faso-Launcher/main/packs/index.json`, puis le
fichier du pack choisi, et refuse tout fichier dont l'empreinte SHA-256 ou la taille diffère de
l'index. Un pack est un fichier de **données** (couleurs) : aucun code n'est téléchargé.

## Ajouter ou modifier un pack d'icônes
1. Créer `icons/<nom>.json` (identifiant `dl_<nom>`, lettres minuscules, chiffres, `_`) :
   ```json
   {
     "format": "faso-launcher-pack", "schemaVersion": 1, "type": "icons",
     "id": "dl_nom", "name": "Nom affiché", "description": "Une phrase.",
     "version": 1, "author": "…", "license": "GPL-3.0-only",
     "backgroundTop": "#RRGGBB", "backgroundBottom": "#RRGGBB",
     "border": "#RRGGBB", "glyph": "#RRGGBB"
   }
   ```
   Couleurs opaques ; contraste du glyphe d'au moins 3:1 sur les deux teintes du fond.
   Pour une mise à jour, augmenter `version`.
2. Régénérer l'index : `python3 tools/packs/build_index.py` (il valide aussi les règles).
3. Ouvrir une PR : la revue humaine vaut validation du contenu ; le test
   `PacksTest › packs publiés dans le dépôt acceptés par l'application` doit passer.

Pas de logo de marque, de sceau officiel, de photo ni de citation dans un pack. Le contenu de ce
dossier est sous la licence du dépôt (GPL-3.0-only), sauf mention contraire dans le pack.
