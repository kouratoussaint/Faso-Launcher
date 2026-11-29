# Cahier des charges fonctionnel
## Objectifs et périmètre
Launcher Android de personnalisation quotidienne aux couleurs du Burkina Faso. Hommage non officiel via collections documentaires choisies par l'utilisateur (portraits autorisés, archives, projets vérifiés et citations contextualisées). Le launcher reste utilisable sans ces collections. Pas de service gouvernemental, campagne, abonnement, publicité ni compte obligatoire. Français V1 ; langues additionnelles V3 après relecture native.

## Fonctionnalités P0 (MVP)
| ID | Module | Comportement / acceptation |
|---|---|---|
| F01 | Bienvenue | Présenter fonctionnalités, statut indépendant et choix de continuer ou quitter ; accès sans réseau. |
| F02 | Rôle HOME | Demander le rôle via système, gérer refus et retour ; ne jamais imposer la sélection. |
| F03 | Accueil | Pages horizontales, grille 4×5 par défaut ajustable, ajout/retrait/déplacement par appui long, restauration après redémarrage. |
| F04 | Dock | 4–5 raccourcis modifiables, accès au tiroir par balayage ou bouton ; ne pas confondre retrait et désinstallation. |
| F05 | Tiroir | Applications réellement installées, grille et tri A–Z, mise à jour après installation/suppression, état vide. |
| F06 | Recherche | Locale, insensible casse/accents ; résultats par nom, lancement au toucher, effacement et état sans résultat. |
| F07 | Dossiers | Glisser une icône sur une autre, renommer, ouvrir, déplacer, retirer ; préserver les applications d'origine. |
| F08 | Fonds d'écran | Collections patrimoine, nature, culture, abstrait, portraits/archives documentaires validées ; import via sélecteur système ; aperçu et application avec confirmation. |
| F09 | Thèmes | Aperçu, application atomique du pack/couleurs/fond, retour au thème précédent ; mode clair et sombre. |
| F10 | Icônes | Cinq packs (Original, Prestige, Émeraude, Ivoire, Rouge), fallback vers icône native pour application non couverte ; taille, forme, libellés. |
| F11 | Widgets | Horloge, date, batterie ; météo facultative si source configurée ; widgets Android via AppWidgetHost, ajout/suppression/redimensionnement et permission système. |
| F12 | Catalogue citations | Consultation volontaire, filtres, favoris locaux, date/source/contexte et lien ; aucune citation non vérifiée en production. Widget facultatif, choisi par l'utilisateur. |
| F13 | Paramètres | Accueil, tiroir, apparence, widgets, fonds, rôle par défaut, confidentialité, à propos ; réinitialisation confirmée. |

## P1 et P2
P1 : gestes configurables (actions autorisées par Android), sauvegarde locale export/import, réduction animations, rotation facultative des fonds locaux, gestion fine des pages et raccourcis, météo avec choix manuel de ville.
P2 : fonds animés, packs téléchargeables avec consentement et taille affichée, éditeur de thèmes, langues nationales, extension du catalogue documentaire. Pas de réseau obligatoire pour les fonctions essentielles.

## Parcours
Premier lancement → bienvenue → choix du rôle système → accueil. Refus → mode aperçu/réglages, nouvelle demande seulement à l'initiative utilisateur. Accueil → balayage haut → tiroir → recherche → application → retour Home. Appui long → fonds/thèmes/widgets/réglages ; annuler conserve l'état. Thème → aperçu → appliquer → confirmation/annuler. Import image → sélecteur Android → aperçu → appliquer. Dossier → renommer → sauvegarde. Tous les parcours prévoient chargement, erreur, état vide et retour.

## Cibles de contenu
Objectif indicatif : 100 icônes et 50 fonds d'écran, sous réserve de ressources licenciées et validées ; ne pas bloquer le moteur HOME sur ces volumes. Les packs peuvent partager des glyphes avec variantes. Pas d'obligation de fournir des portraits ou citations pour terminer le MVP technique.
