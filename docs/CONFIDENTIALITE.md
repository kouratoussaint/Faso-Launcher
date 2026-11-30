# Politique de confidentialité — Faso Launcher

> Version 1.0, validée par le propriétaire le 29/11/2026, rédigée à partir du code réellement livré
> (audit de la phase 5). Toute évolution du code (météo, téléchargements…) impose de la mettre à
> jour avant publication.

Éditeur : FasoSoft — contact@fasosoft.com. Identifiant de l'application : `com.fasosoft.fasolauncher`.

Faso Launcher est une application indépendante et non officielle. Non affiliée au gouvernement du
Burkina Faso ni à la Présidence.

## En résumé
- Aucune donnée n'est collectée ni vendue par FasoSoft ; aucun serveur FasoSoft.
- Par défaut, l'application n'envoie rien. Deux fonctions en ligne, facultatives : la **météo**,
  désactivée tant que vous ne l'activez pas, et le **téléchargement de packs**, uniquement quand vous
  le demandez (voir ci-dessous).
- Pas de compte, pas de publicité, pas de mesure d'audience, pas de rapport de plantage automatique.
- Aucune opinion, aucun profil politique n'est recueilli.

## Données traitées sur le téléphone uniquement
| Donnée | Pourquoi | Où | Durée |
|---|---|---|---|
| Liste des applications lançables (nom, icône) | Afficher le tiroir, la recherche, l'accueil | Lue à la demande via le service système `LauncherApps`, gardée en mémoire | Tant que l'application tourne |
| Disposition de l'accueil (pages, dock, dossiers, widgets) | Retrouver votre accueil | Base locale privée (Room) | Jusqu'à réinitialisation ou désinstallation |
| Préférences (thème, grille, icônes, mode sombre…) | Appliquer vos réglages | Fichier local privé (DataStore) | Idem |
| Thèmes personnalisés (nom, deux couleurs, pack d'icônes ; 12 au maximum) | Appliquer vos thèmes | Fichier local privé | Jusqu'à leur suppression ou la désinstallation |
| Images importées comme fond d'écran (6 au maximum) | Les réappliquer | Dossier privé de l'application, copie redimensionnée | Jusqu'à leur suppression dans la galerie ou la désinstallation |
| Favoris du catalogue (facultatif) | Retrouver vos citations favorites | Base locale privée | Jusqu'au retrait du favori ou la désinstallation |
| Fichier de sauvegarde (facultatif) : disposition de l'accueil (identifiants des applications placées), réglages, favoris, thèmes personnalisés | Restaurer votre accueil, par exemple sur un nouveau téléphone | Uniquement à votre demande, dans le fichier et à l'emplacement que vous choisissez (sélecteur de documents d'Android) ; ni image, ni identifiant d'appareil, ni widget d'autres applications | Tant que vous conservez ce fichier ; Faso Launcher ne l'envoie nulle part |

Les images sont choisies avec le sélecteur de photos du système : l'application n'a pas accès à
l'ensemble de vos photos. Les widgets d'autres applications sont affichés par Android ; leur contenu
relève de ces applications.

**Sauvegarde manuelle** : Réglages > « Sauvegarder l'accueil » / « Restaurer une sauvegarde ». Le
fichier vous appartient ; si vous le placez dans un dossier synchronisé (par exemple un service de
stockage en ligne), c'est ce service qui le transfère, selon ses propres conditions.

## Météo (facultative, désactivée par défaut)
Si vous l'activez (Réglages > Météo), l'application interroge directement le service
**Open-Meteo** (https://open-meteo.com), en HTTPS :
- **recherche de ville** : le nom de ville que vous tapez ;
- **prévisions** : les coordonnées de la ville choisie, arrondies à 0,01° (environ 1 km).

Votre position n'est jamais lue (aucune autorisation de localisation). Comme pour tout service en
ligne, Open-Meteo voit l'adresse IP de connexion ; ses propres conditions s'appliquent
(https://open-meteo.com/en/terms). Aucun compte, aucun identifiant d'appareil, aucun cookie.
Actualisation au plus une fois par heure, uniquement quand le widget Météo est affiché ; aucune
activité en arrière-plan. La ville choisie et les dernières prévisions sont conservées sur le
téléphone. **Désactiver et effacer** : Réglages > Météo > « Désactiver et effacer les données météo ».

## Packs à télécharger (à votre demande uniquement)
Packs d'icônes ou de fonds d'écran (fichiers de couleurs et de styles de dessin, sans image ni code).
Réglages > Icônes > « Packs à télécharger ». Rien n'est téléchargé tant que vous n'appuyez pas sur
« Afficher les packs disponibles ». L'application télécharge alors, en HTTPS, la liste puis le pack
choisi depuis le dépôt public du projet sur GitHub (`raw.githubusercontent.com`), qui voit
l'adresse IP de connexion. Aucune donnée personnelle n'est envoyée. Les packs installés sont
conservés dans le dossier privé de l'application et se suppriment depuis l'écran Icônes.

**Aucune sauvegarde automatique** : la sauvegarde cloud et le transfert d'appareil sont désactivés pour
ces données (`allowBackup=false`, règles d'exclusion).

## Autorisations
| Autorisation | Usage |
|---|---|
| `SET_WALLPAPER` | Appliquer le fond d'écran que vous choisissez |
| `REQUEST_DELETE_PACKAGES` | Ouvrir la confirmation système de désinstallation quand vous la demandez |
| `INTERNET` | Uniquement pour la météo facultative (si vous l'activez) et les packs que vous demandez |

L'application ne demande ni localisation, ni contacts, ni appareil photo, ni accès à
toutes les applications (`QUERY_ALL_PACKAGES`), ni service d'accessibilité. La visibilité des
applications est limitée aux applications lançables (déclaration `<queries>`).

## Vos choix
- Faso Launcher ne devient écran d'accueil que si vous le choisissez dans la boîte de dialogue
  d'Android ; vous pouvez revenir à tout moment à votre launcher précédent (Paramètres > Applications
  par défaut).
- Réinitialiser l'accueil (disposition et réglages) : Réglages > Écran d’accueil > « Réinitialiser l’accueil ».
  Les fonds importés se suppriment un par un dans la galerie.
- Tout effacer : Paramètres Android > Applications > Faso Launcher > Stockage > Effacer les données,
  ou désinstaller l'application.

## Déclaration Play « Sécurité des données » (projet, à confirmer par le propriétaire)
Recommandation prudente : **Position approximative** — collectée (envoyée au fournisseur météo),
facultative (désactivée par défaut), finalité « Fonctionnalités de l'application », non partagée
(Open-Meteo agit comme prestataire du service demandé), non conservée par FasoSoft. Aucune autre
donnée collectée ou partagée. Chiffrement en transit : oui (HTTPS). Suppression : par l'utilisateur,
sur l'appareil (voir ci-dessus).

## Contact
FasoSoft : contact@fasosoft.com
