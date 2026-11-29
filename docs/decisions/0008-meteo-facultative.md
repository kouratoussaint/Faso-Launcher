# ADR 0008 — Météo facultative (Open-Meteo)

Date : 29/11/2026 — Statut : accepté

## Contexte
Cahier des charges F11 : « météo facultative si source configurée » ; feuille de route V2. Le
propriétaire a accepté le 29/11/2026 que la météo et le téléchargement de packs utilisent Internet,
désactivés par défaut. Architecture : « réseau HTTPS, timeout et cache, pas de géolocalisation précise ».

## Décision
- Fournisseur : **Open-Meteo** — sans clé ni compte, gratuit pour un usage non commercial (moins de
  10 000 appels par jour), données CC BY 4.0. Faso Launcher étant gratuit et sans publicité, l'usage
  est non commercial. Attribution dans Réglages > Météo et À propos.
- **Désactivée par défaut** ; aucune requête avant activation explicite et choix d'une ville.
- Ville saisie par l'utilisateur (géocodage Open-Meteo) ; **aucune autorisation de localisation** ;
  coordonnées arrondies à 0,01° (≈ 1 km) dans les requêtes de prévision.
- Réseau : `HttpsURLConnection` (aucune dépendance ajoutée), HTTPS uniquement
  (`usesCleartextTraffic=false`), délais de 10 s, réponses limitées à 256 Ko, pas de redirection ni de
  cookie, User-Agent identifiant l'application et son dépôt.
- Actualisation au plus une fois par heure, uniquement pendant que le widget est affiché
  (`repeatOnLifecycle(STARTED)`) : aucun travail en arrière-plan. Cache local (DataStore « weather ») ;
  en cas d'erreur, les dernières données restent affichées avec l'erreur.
- Effacement complet en un geste (désactivation + ville + cache).
- Autorisation `INTERNET` ajoutée au manifeste ; `ManifestTest` mis à jour.
- Le widget « weather » est restaurable par la sauvegarde ; la ville n'est pas incluse dans le fichier.

## Vérification
`WeatherTest` (6 : adresses, arrondi indépendant de la langue, lecture des réponses, codes OMM,
aucun appel quand désactivée, une requête par heure au plus, cache conservé en cas d'erreur,
effacement) et `WeatherFlowTest` sur émulateurs contre le vrai service (ignoré si le réseau est
indisponible, échec si la réponse est illisible).
