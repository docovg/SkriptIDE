# Projet Java

Éditeur de texte Java 17 utilisant Swing, conçu comme base d'un IDE pour Skript.

## Prérequis

- Java 17 ou supérieur

## Lancer l'application

```bash
./scripts/run.sh
```

Sur macOS, le script génère une application native dans
`out/macos/Skript IDE.app`. Cela active la barre de menus macOS localisée,
le menu À propos, les préférences et l'icône native de l'application.

La commande ouvre un bloc-notes avec :

- écran d'accueil avec création, ouverture et projets récents ;
- projets représentés par des dossiers contenant des fichiers `.sk` ;
- création, ouverture et enregistrement de fichiers ;
- édition de plusieurs fichiers dans des onglets ;
- explorateur de projet avec création, renommage et suppression ;
- ouverture des fichiers au simple clic et fermeture des onglets au clic molette ;
- glisser-déposer depuis Finder ou entre les dossiers du projet ;
- couper, copier, coller, dupliquer et copier les chemins depuis l'explorateur ;
- prise en charge des fichiers Skript `.sk` ;
- coloration syntaxique Skript ;
- autocomplétion contextuelle avec `Ctrl+Espace` et snippets ;
- catalogues de syntaxes d'addons importables en JSON ;
- profils de compilation `CONCATENATE` et `PER_FILE` ;
- console de diagnostics de compilation ;
- interface moderne et plate (onglets à indicateur d'accent, barres de défilement fines, boutons arrondis) ;
- thèmes clair et sombre ;
- palettes de couleurs personnalisables et persistantes ;
- numéros de lignes synchronisés avec l'éditeur ;
- affichage de la ligne, de la colonne et du nombre de lignes de code ;
- raccourcis clavier standards ;
- protection contre la fermeture avec des modifications non enregistrées.

Un nouveau projet contient automatiquement un fichier `main.sk`. Depuis
l'éditeur, `Fichier > Fermer le projet` permet de revenir à l'écran d'accueil.

Les paramètres propres au projet sont enregistrés dans
`.skriptide/project.json`. Un exemple de catalogue d'addon est disponible dans
`docs/addon-example.json`.

## Lancer les tests

```bash
./scripts/test.sh
```

## Structure

```text
src/
├── main/java/fr/abdelnaim/skriptide/
│   ├── GreetingService.java
│   ├── Main.java
│   └── MainFrame.java
└── test/java/fr/abdelnaim/skriptide/
    └── GreetingServiceTest.java
```
