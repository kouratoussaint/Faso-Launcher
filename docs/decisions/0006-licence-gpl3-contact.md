# ADR 0006 — Licence GPL-3.0 et contact

Date : 29/11/2026 — Statut : accepté

## Décisions du propriétaire
- Licence du code : **GNU GPL version 3**, retenue au sens strict (`GPL-3.0-only`). Passer à « version 3
  ou ultérieure » (`GPL-3.0-or-later`) ne demanderait que de modifier les mentions.
- Titulaire des droits et éditeur : **FasoSoft**. Contact : **contact@fasosoft.com**.

## Mise en œuvre
- `LICENSE` à la racine : texte officiel (paquet Debian `base-files`, identique à `gpl-3.0.txt` de la
  FSF : 674 lignes, 35 149 octets, SHA-256
  `3972dc9744f6499f0f9b2dbf76696f2ae7ad8af9b23dde66d6af86c9dfb36986`).
- Copie dans l'application (`assets/licences/GPL-3.0.txt`). L'écran À propos affiche les mentions
  légales appropriées (article 5 d) : copyright, absence de garantie, licence et accès au texte
  complet, emplacement du code source ; ainsi que le contact.
- Conditions supplémentaires (article 7 b et e) : aucun droit sur les noms « Faso Launcher »,
  « FasoSoft » ni sur le logo au titre du droit des marques ; une version modifiée redistribuée doit
  porter un autre nom et un autre logo et ne pas laisser croire qu'elle provient de FasoSoft.
- Compatibilité vérifiée : bibliothèques Apache 2.0 intégrables dans un programme GPL-3.0 ; polices
  OFL 1.1 distribuables avec lui sous leur propre licence.
- Contact ajouté à la politique de confidentialité, à la fiche Play et à la procédure de publication.
- Test : `AboutScreenTest` (texte GPL complet embarqué ; mentions, code source, contact et licence
  intégrale affichés).

## Remarques
- La GPL impose de fournir le code source correspondant à chaque version distribuée : le dépôt public
  le permet, à condition que chaque version publiée corresponde à un commit de `main` (le workflow
  Release construit depuis `main`).
- Ces mentions ne valent pas conseil juridique ; une relecture par un juriste reste possible.
