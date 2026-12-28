# Game Panel A07 — compilation GitHub

## Compiler l'APK

1. Crée un dépôt GitHub et envoie-y tous les fichiers de ce dossier (sans le dossier parent).
2. Dans GitHub, ouvre l'onglet **Actions**.
3. Lance **Build Game Panel A07 APK** avec **Run workflow** (ou pousse un commit sur `main`).
4. À la fin du workflow, ouvre l'exécution réussie et télécharge l'artefact **GamePanelA07-debug**.
5. L'APK de test se nomme `app-debug.apk`.

## Fonctions présentes

- Icône d'application (adaptive icon violette sur fond sombre).
- Panneau flottant : un bouton « GP » apparaît pendant les jeux de la liste et pendant l'utilisation des apps du panneau. Touche-le pour ouvrir le panneau.
- Liste « Jeux avec panneau » : décoche un jeu pour que le bouton n'y apparaisse plus. Les jeux que Android signale comme tels sont activés par défaut.
- Liste « Apps du panneau » : modifiable depuis l'app ou depuis le panneau lui-même (« MODIFIER LES APPS »). Touche une app dans le panneau pour la lancer.
- Ouverture en fenêtre flottante : les apps du panneau s'ouvrent en fenêtre libre via `am start --windowingMode 5`, lancé par Shizuku. Si la commande échoue, l'app s'ouvre en plein écran. Le bouton « OUVERTURE FLOTTANTE » (dans le panneau et dans l'écran principal) désactive ce comportement.
- Sauvegarde durable des listes (SharedPreferences).
- Optimisation via Shizuku : lance `am kill` sur les applications utilisateur inutilisées. Ne touche ni aux applications système, ni à l'app en cours, ni aux apps du panneau, ni à l'accueil, ni au clavier par défaut.
- Mode de jeu Android : essai expérimental conservé.

## Permissions à accorder sur le téléphone

- **Affichage par-dessus les autres applications** : pour le bouton flottant.
- **Accès à l'utilisation** (Paramètres > Applications spéciales > Accès aux données d'utilisation) : pour savoir quelle app est au premier plan.
- **Shizuku** démarré et autorisé pour Game Panel A07 : pour l'optimisation.

## Important — état réel du projet

Ce dépôt n'a pas encore été testé sur un Galaxy A07 réel. Les vérifications faites en préparation portent sur la compilation Java contre des faux SDK Android, pas sur le comportement à l'écran.

À vérifier sur l'appareil :
- le bouton apparaît bien dans un jeu de la liste et disparaît hors de ce jeu ;
- le panneau reste lisible sur l'écran du A07 ;
- l'optimisation ferme bien les applications attendues (et rien d'autre) ;
- le lancement des apps du panneau fonctionne avec les apps réellement installées.

Limites connues :
- Si le panneau est activé alors qu'un jeu est déjà ouvert, le bouton n'apparaît qu'après un changement d'application.
- Le mode flottant n'est pas garanti sur le Galaxy A07 : il dépend du firmware. Sans fenêtres libres, Android ouvre l'app en plein écran (repli automatique). Le mode flottant nécessite Shizuku démarré et autorisé ; sans lui, les apps s'ouvrent en plein écran.
- Un jeu peut se mettre en pause quand une autre fenêtre prend le focus. À vérifier avec un jeu en ligne comme Call of Duty Mobile.
- Les nouveaux jeux installés ne sont pas ajoutés automatiquement à la liste : ajoute-les à la main dans « Jeux avec panneau ».
- L'interrogation toutes les secondes consomme un peu de batterie tant que le panneau est actif.
- L'APK debug générée par GitHub Actions est destinée aux tests. Une version distribuable devra être signée avec une clé de publication protégée.

## Limites Android à respecter

- Shizuku n'est pas un accès root et ne garantit pas l'accès à toutes les opérations système.
- Le nettoyage ne doit jamais tuer des processus système, le jeu actif, les applications explicitement conservées ou les services essentiels.
- Une commande Game Mode n'augmente pas automatiquement les FPS. Le support dépend de la version Android, du firmware Samsung et du jeu.
- Ne lance pas de commandes de nettoyage agressives ou de commandes shell inconnues sur ton téléphone.
