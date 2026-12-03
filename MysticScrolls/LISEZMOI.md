# Mystic Scrolls — V0.1 (Minecraft Java 1.12.2 / Forge)

Contenu de cette version : le **Parchemin de Foudre**, l'interface de sélection des pouvoirs, et tout le pouvoir de Foudre.
(Infection et Vide apparaissent dans l'interface en grisé « bientôt ».)

## 1. Compiler le mod avec GitHub (rien à installer)

1. Crée un compte gratuit sur https://github.com
2. Clique sur **+** (en haut à droite) → **New repository**. Nom : `MysticScrolls`. Laisse le reste par défaut → **Create repository**.
3. Sur la page du dépôt, clique sur **uploading an existing file**.
4. Ouvre le dossier `MysticScrolls` extrait de ce zip et **glisse TOUT son contenu** dans la page GitHub
   (les dossiers `.github` et `src`, et les fichiers `build.gradle`, etc.).
   - Si tu ne vois pas le dossier `.github` : Windows → Affichage → Éléments masqués ; Mac → Cmd+Maj+.
   - Il est indispensable : c'est lui qui dit à GitHub de compiler.
5. Attends la fin de l'envoi, puis clique sur **Commit changes**.
6. Onglet **Actions** : une compilation démarre toute seule (3 à 8 minutes la première fois).
7. Une coche verte = réussi. Clique sur la compilation, descends tout en bas à **Artifacts**, télécharge `MysticScrolls-jar`.
   Dézippe : tu obtiens `MysticScrolls-0.1.0.jar`.
8. Une croix rouge = erreur : clique sur l'étape en rouge, copie les lignes d'erreur et envoie-les moi.

## 2. Installer dans Minecraft

1. Installe **Forge 1.12.2** (version recommandée 14.23.5.2860) et lance le jeu une fois avec ce profil.
2. Mets `MysticScrolls-0.1.0.jar` dans le dossier `mods` (`%appdata%\.minecraft\mods` sous Windows).
3. Lance le profil Forge.

## 3. Tester

1. Monde en **créatif**. Onglet créatif **Mystic Scrolls** (ou `/give @p mysticscrolls:scroll_lightning`).
2. **Clic droit** avec le parchemin : le pouvoir est appris et l'interface s'ouvre.
   Clique sur **Foudre** pour l'activer.
3. Touches (modifiables dans Options → Contrôles → Mystic Scrolls) :

| Touche | Action |
|---|---|
| R (maintenir puis relâcher) | Sphère électrique, plus tu charges plus elle est forte |
| G | Foudre à l'endroit où tu regardes |
| V | Foudre sur soi : tu es « surchargé » pendant 20 s |
| B | Laser de foudre (nécessite d'être surchargé), puis 30 s de ralentissement sans pouvoir courir |
| N | Charge armes et outils pendant 60 s : plus rapides + électrocution des cibles |

Un petit affichage discret sur le côté droit de l'écran rappelle les touches.
Pour désactiver le pouvoir : reclique droit avec le parchemin → « Désactiver le pouvoir ».
