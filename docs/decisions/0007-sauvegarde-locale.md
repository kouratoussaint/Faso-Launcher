# ADR 0007 — Sauvegarde locale de l'accueil (lot V2)

Date : 29/11/2026 — Statut : accepté

## Contexte
Cahier des charges, P1 : « sauvegarde locale export/import ». La sauvegarde automatique d'Android
reste désactivée (ADR 0001) : elle restaurerait des identifiants de widgets invalides sur un autre
appareil et transférerait des données sans action explicite de l'utilisateur.

## Décision
- Export et import **manuels**, depuis Réglages, dans un document choisi par l'utilisateur via le
  sélecteur du système (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`) : aucune autorisation de
  stockage, aucun accès réseau.
- Format JSON lisible, versionné (`format: faso-launcher-sauvegarde`, `schemaVersion: 1`), tolérant
  aux champs inconnus d'une version future ; refus d'un format inconnu, d'une version plus récente,
  d'un fichier de plus de 1 Mo ou de plus de 20 pages / 1 000 éléments.
- Contenu : pages (applications, dossiers, widgets Faso), dock, réglages, citations favorites.
  Exclus : widgets d'autres applications (autorisations propres à l'appareil), applications du profil
  professionnel, images et fonds d'écran, tout identifiant d'appareil.
- Restauration : confirmation obligatoire ; disposition remplacée en une transaction Room, puis
  réglages en une seule écriture DataStore. Les applications absentes du téléphone sont ignorées ;
  si l'activité exportée n'existe plus mais que l'application est installée, sa première activité
  est utilisée ; un dossier réduit à une application redevient une icône ; tout élément hors grille,
  en collision ou de type inconnu est écarté ; les identifiants de thème ou de pack inconnus
  reprennent leur valeur par défaut. Un bilan (restaurés, absents, écartés) est affiché.
- Les identifiants de widgets Android de la disposition remplacée sont libérés.

## Vérification
`BackupCodecTest` (6), test d'aller-retour en base dans `HomeLayoutRepositoryTest`, et
`BackupFlowTest` sur émulateurs (fichier réel, réinitialisation, restauration à l'identique des
réglages et de la disposition ; ouverture du sélecteur de documents depuis Réglages).
