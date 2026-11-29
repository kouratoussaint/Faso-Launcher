# ADR 0003 — Thèmes, packs d'icônes et fonds d'écran

Date : 29/11/2026 — Statut : accepté

## Thèmes
- Cinq thèmes (Faso Original, Prestige, Dan Fani, Nature, Ivoire), chacun avec une palette sombre et
  une palette claire, un pack d'icônes et un fond intégré. Mode d'affichage : « Selon le thème »
  (défaut), Système, Clair, Sombre.
- **Toutes les palettes sont vérifiées par test** (WCAG AA : texte 4,5:1, accents et composants 3:1).
  Le test a révélé que le rouge de la charte (#D91022) n'atteint que 2,45:1 sur le vert profond : les
  palettes sombres utilisent un rouge éclairci (#FF6B6B) pour les actions destructives.
- Application **atomique** : le fond (si demandé) est appliqué d'abord ; en cas d'échec, aucune
  préférence ne change. Thème, pack et mode sont écrits dans une seule transaction DataStore et
  l'ancien thème est mémorisé (« Revenir au thème précédent »).

## Packs d'icônes
- Cinq packs (Original, Prestige, Émeraude, Ivoire, Rouge) + « Icônes du système ».
- Glyphes **originaux** dessinés en code (téléphone, messages, appareil photo, navigateur, réglages,
  galerie, contacts, agenda, horloge, calculatrice, courriel, plans, musique, fichiers, boutique) :
  aucun logo de marque n'est reproduit.
- L'association application → glyphe se fait par **rôle système** (application par défaut pour
  composer un numéro, envoyer un SMS, naviguer…), pas par liste de marques. Les applications non
  couvertes gardent leur icône native, présentée dans le cadre du pack (repli exigé par F10).
- Contraste glyphe/fond de chaque pack ≥ 3:1 (test).
- Forme (coussin, arrondie, cercle), taille et étiquettes réglables.

## Fonds d'écran
- 15 illustrations **originales dessinées en code** (Patrimoine : motifs muraux, greniers ; Culture :
  motifs inspirés du tissage Faso Dan Fani ; Nature : savane, baobab, dunes ; Abstrait). Elles sont
  étiquetées « Illustration » et ne représentent aucun lieu, monument ou personne réels.
- Collection « Archives » (portraits/archives documentaires) **vide** : elle ne sera alimentée
  qu'avec source, contexte, date, licence et validation humaine (docs/ressources).
- Application via `WallpaperManager.setBitmap` (permission normale `SET_WALLPAPER`) sur l'accueil,
  le verrouillage ou les deux, après aperçu et confirmation ; annuler n'a aucun effet.
- Import : sélecteur photo d'Android (aucune permission de stockage), type MIME vérifié, 25 Mo
  maximum, décodage borné (échantillonnage) puis recadrage centré à la taille de l'écran, copie JPEG
  locale dans le stockage interne (noms de fichiers validés, pas de traversée de chemin), 6 copies
  maximum.
- Le fond système n'est jamais lu (cela exigerait une permission supplémentaire) : seule la dernière
  référence appliquée par Faso Launcher est mémorisée, pour les aperçus et le retour arrière.

## Limites
- Le retour au thème précédent rétablit le fond intégré du thème, pas un fond appliqué hors de
  Faso Launcher (non lisible sans permission).
- Polices, glyphes et illustrations : propositions à valider par le propriétaire avant publication.
