# Instructions permanentes pour Claude
- Le dépôt public existant se nomme `Faso-Launcher`. Inspecter le dépôt, préserver le travail existant ; ne pas forcer de push ni inventer son URL. Branches courtes, PR et commits explicites.
- Développer un véritable launcher Android HOME en Kotlin ; Compose pour l'interface et interopérabilité Views pour les widgets Android. Pas de Flutter, pas de WebView pour l'accueil.
- Gratuit, sans publicité, sans compte, sans traçage par défaut. Données locales ; pas de backend obligatoire. Français initial, chaînes externalisées.
- Le logo maître est `03_Identite_visuelle/logo_maitre.png`. Ne jamais lui substituer les logos divergents des maquettes. Les références sont visuelles, pas des captures de l'application réelle.
- Respecter l'autonomie : choix explicite du launcher par défaut, retour possible au launcher précédent, widgets et contenus documentaires facultatifs, aucun affichage politique imposé ni notification politique automatique. Ne pas profiler les utilisateurs selon leurs opinions.
- Ne jamais inventer de citations, d'attributions, de réalisations ou de droits d'image. Toute publication documentaire exige source, contexte, date, licence et validation humaine. Ne pas employer de sceau gouvernemental ni prétendre à une affiliation.
- Respecter les restrictions Android et Play ; ne pas contourner les autorisations, ne pas utiliser AccessibilityService pour simuler des fonctions système. Ne pas masquer les protections système ni les contrôles parentaux.
- Aucune clé, certificat privé, donnée personnelle, journal d'applications ou secret dans le dépôt public. Dépendances vérifiées, versions verrouillées et actions CI épinglées avant release.
- Pour chaque phase : plan court, code réel, tests, lint, compilation, documentation et bilan des limites. Ne pas déclarer un test réussi sans preuve. Voir les critères d'acceptation.

## Correspondance des chemins dans ce dépôt
- Logo maître (original, non modifié) : `design/logo_maitre.png`. Les icônes de l'application en sont dérivées par `tools/generate_logo_assets.py` (détourage des coins noirs et redimensionnement uniquement).
- Spécifications du kit : `docs/specifications/`, index des maquettes : `docs/maquettes/INDEX.md`, règles des ressources : `docs/ressources/`.
- Décisions techniques : `docs/decisions/`, avancement et limites par phase : `docs/AVANCEMENT.md`.
