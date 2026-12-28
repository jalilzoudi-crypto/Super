# Game Panel A07 — compilation GitHub

## Compiler l'APK

1. Crée un dépôt GitHub et envoie-y tous les fichiers de ce dossier.
2. Dans GitHub, ouvre l'onglet **Actions**.
3. Lance **Build Game Panel A07 APK** avec **Run workflow** (ou pousse un commit sur `main`).
4. À la fin du workflow, ouvre l'exécution réussie et télécharge l'artefact **GamePanelA07-debug**.
5. L'APK de test se nomme `app-debug.apk`.

## Important — état réel du projet

Ce dépôt est une base de développement et un workflow de compilation, pas une version finale validée sur un Galaxy A07.
L'environnement de préparation ne contient pas Android SDK/Gradle, donc aucune compilation locale ni vérification sur appareil n'a été effectuée.

Fonctions présentes dans cette base :
- écran d'accueil sombre et interface Game Panel A07 ;
- sélection des applications installées ;
- intégration initiale de l'API Shizuku et demande d'autorisation ;
- essai réversible de la commande Android Game Mode pour l'application elle-même.

À terminer avant de parler de version finale :
- vrai panneau flottant interactif et lancement fiable des applications ;
- sauvegarde durable de la liste des applications ;
- choix du jeu actif et liste d'exclusion pour le nettoyage ;
- tests de compatibilité avec le firmware exact du Galaxy A07 ;
- validation des commandes Shizuku sur l'appareil.

## Limites Android à respecter

- Shizuku n'est pas un accès root et ne garantit pas l'accès à toutes les opérations système.
- Android ne permet pas à une application ordinaire de forcer toutes les applications à s'ouvrir en fenêtre flottante.
- Le nettoyage ne doit jamais tuer des processus système, le jeu actif, les applications explicitement conservées ou les services essentiels.
- Une commande Game Mode n'augmente pas automatiquement les FPS. Le support dépend de la version Android, du firmware Samsung et du jeu.
- L'APK debug générée par GitHub Actions est destinée aux tests. Une version distribuable devra être signée avec une clé de publication protégée.

Ne lance pas de commandes de nettoyage agressives ou de commandes shell inconnues sur ton téléphone.
