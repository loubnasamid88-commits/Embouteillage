# Embouteillage (Rush Hour) — Mini-projet POO n°49

Application Java Swing (aucune dépendance externe, JDK 11+ suffit).

## Lancer dans VS Code
1. Installer l'extension **Extension Pack for Java**.
2. `File > Open Folder...` → ouvrir le dossier `Embouteillage` (celui qui contient `src` et `levels`).
3. Ouvrir `src/rushhour/Main.java` → cliquer sur **Run** (au-dessus de `main`).

## Lancer en ligne de commande (depuis la racine du projet)
    javac -encoding UTF-8 -d out $(find src -name "*.java")     # Linux / Mac
    java -cp out rushhour.Main
(Windows PowerShell : `javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName`)

> Important : lancer depuis la racine du projet, car les niveaux sont lus dans le dossier `levels/`.

## Fonctionnalités
- Grille 6×6, voitures (2 cases) et camions (3 cases), glisser-déposer dans leur axe (blocage par les autres véhicules).
- Voiture rouge sur la ligne de sortie ; victoire quand elle atteint le bord droit.
- Compteur de coups (un glissement de plusieurs cases = 1 coup), annulation, recommencer.
- 10 niveaux dans `levels/` (fichiers texte), chargement d'un fichier au choix.
- Solveur BFS : nombre de coups **optimal** affiché, bouton Indice, bouton Résoudre (animation de la solution).
- Éditeur de niveaux : poser/supprimer des véhicules, vérifier avec le BFS, enregistrer, jouer.

## Format d'un fichier niveau
    # Nom du niveau
    ..AAB.
    ....B.
    RR..BC
    ...DDC
    ...E..
    ...E..
`.` = vide, `R` = voiture rouge (horizontale), une lettre = un véhicule (2 lettres = voiture, 3 = camion).

## Architecture (séparation modèle / vue)
| Paquet | Classes |
|---|---|
| `model` | `Vehicle` (abstraite), `Car`, `Truck`, `Orientation`, `Board`, `Level`, `GameModel`, `GameListener` |
| `solver` | `Solver` (BFS sur les états, `Move`, `Result`) |
| `io` | `LevelLoader`, `LevelFormatException` |
| `view` | `MainFrame`, `GamePanel`, `EditorDialog`, `BoardRenderer` |
