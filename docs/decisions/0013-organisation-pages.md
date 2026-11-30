# ADR 0013 — Organisation fine des pages de l'accueil

Date : 30/11/2026 — Statut : accepté

## Décision
- Menu de l'accueil (appui long) > « Organiser les pages » : aperçu de toutes les pages en
  miniatures schématiques (applications, dossiers, widgets dessinés sans charger d'icône, donc léger
  sur les téléphones d'entrée de gamme).
- Actions par page : déplacer à gauche / à droite, définir comme **page principale**, supprimer.
  Toucher une miniature affiche la page.
- **Page principale** : le bouton Accueil y ramène et l'accueil s'ouvre dessus. Stockée par
  identifiant de page dans les réglages ; si la page disparaît, la première page est utilisée. Après
  restauration d'une sauvegarde (nouveaux identifiants), elle redevient la première page.
- **Suppression d'une page non vide** après confirmation indiquant le nombre d'éléments : ils sont
  seulement retirés de l'accueil, **aucune application n'est désinstallée** ; les identifiants des
  widgets Android de la page sont libérés. La dernière page ne peut pas être supprimée.
- Déplacements animés (`animateItem`), sans animation si « Réduire les animations » ; son de dépôt
  et de suppression soumis au réglage « Sons de l'interface ».

## Vérification
`HomeLayoutRepositoryTest` (déplacement, bornes, suppression avec libération des widgets, dernière
page conservée) et `PagesFlowTest` sur émulateurs (déplacement, page principale utilisée par le
bouton Accueil, suppression confirmée d'une page non vide, état vérifié en base).
