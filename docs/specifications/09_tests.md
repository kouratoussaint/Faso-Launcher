# Plan de tests et critères de sortie
| Test | Résultat attendu |
|---|---|
| HOME rôle accepté/refusé | Choix système respecté, pas de boucle ni écran bloqué |
| Changement de launcher | Retour au launcher précédent possible |
| Install/uninstall app | Tiroir actualisé ; aucun raccourci cassé silencieusement |
| Recherche accents/casse | Résultats cohérents et état vide |
| Drag/drop/dossiers | Pas de chevauchement, persistance après redémarrage |
| Thème/pack | Aperçu, application, fallback icône, retour ancien thème |
| Fond importé | Sélecteur système, aperçu, annulation sans effet |
| Widgets | Bind/refus/annulation/configuration, suppression sans fuite d'ID |
| Offline | Accueil, apps, recherche, thèmes locaux sans réseau |
| Accessibilité | TalkBack, font scale 200%, contrastes et cibles 48dp |
| Permissions | Aucun accès injustifié, refus géré |
| Catalogue | Source/contexte/licence obligatoires ; non vérifiés exclus |
| Process death / rotation | État cohérent et données intactes |
| Sauvegarde (P1) | Export/import valide, JSON malformé rejeté, widgets rebinding |

Matrice : API 26, 29, 33, 35/36 ; émulateur + appareil entrée de gamme (2–3 Go RAM) + Samsung Galaxy S22 Ultra si disponible. Tester navigation boutons/gestes, écran étroit, mode sombre/clair, batterie faible. Cibles indicatives mesurées sur appareil réel : accueil froid <2 s, recherche locale <150 ms pour 300 apps, aucune ANR/crash dans scénario de 30 min ; consigner conditions et mesures, ajuster après profilage. Pas de chiffre de consommation garanti avant mesures. Utiliser Macrobenchmark si compatible, profiler allocations et frames ; aucun polling continu pour horloge hors écran.
Sortie MVP : P0 accepté, CI verte, zéro défaut bloquant, audit données et droits effectué, rollback HOME testé, documentation et version candidate prêtes. Tests unitaires pour grille, tri, filtre, migration, validation catalogue ; instrumentation pour rôle et widgets selon contraintes émulateur.
