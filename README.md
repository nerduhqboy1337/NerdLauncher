# Nerd Launcher

Launcher Minecraft cross-platform pour **Nerds Nations** — `5.180.34.96:10705`.

Fork de [NyleLauncher](https://github.com/NYL3E/NyleLauncher) (MIT).
Logo : emoji 🤓 de [Twemoji](https://github.com/twitter/twemoji) (Twitter, [CC-BY 4.0](https://creativecommons.org/licenses/by/4.0/)), fichier `src/main/resources/images/logo.png`.

## Features

- Connexion **Microsoft** (compte officiel Minecraft Java Edition)
- Mode **hors-ligne** (session locale, sans compte Microsoft)
- **Mise à jour automatique** du modpack à chaque lancement via `manifest.json`
- Lancement direct dans le serveur `5.180.34.96:10705`, état du serveur en direct (joueurs, ping)
- Carte en direct : http://5.180.34.96:10706
- Paramètres : mémoire, fenêtre du jeu, arguments JVM, barre système, source du modpack, dépannage
- Interface noir et or (#FFD700 / #FFAA00), police Montserrat
- Loader : **NeoForge 21.1.268** pour Minecraft 1.21.1

## Stack

- Java 21, JavaFX 21
- Installeur NeoForge officiel en mode client
- OpenAuth pour Microsoft OAuth
- Build : Gradle, Shadow Plugin

## Développement

```bash
./gradlew run            # lance le launcher
./gradlew test           # tests
./gradlew shadowJar      # build/libs/nerdlauncher-<version>.jar
./gradlew icones         # régénère app_icon.png/.ico/.icns depuis images/logo.png
```

Le launcher garde ses données dans `%APPDATA%/Nerd Launcher` (jeu, comptes, réglages) et ses
journaux dans `%LOCALAPPDATA%/NerdLauncher/Logs`. `-Dnerd.root=<dossier>` déplace tout (tests).

## Structure

- `src/main/java/fr/nylerp/launcher/` — code Java (package historique conservé pour simplifier le fork)
  - `LauncherApp.java` — fenêtre et navigation (connexion → accueil → paramètres)
  - `ui/nerd/` — écrans noir/or : `Connexion`, `Accueil`, `Parametres`, `Marque` (logo et icônes de l'application)
  - `auth/` — Microsoft + hors-ligne
  - `launch/NeoForgeInstaller.java` — installeur officiel NeoForge en mode client
  - `launch/MinecraftLauncher.java` — ligne de commande NeoForge (module path, arguments JVM)
  - `update/ModpackUpdater.java` — synchro du modpack via `manifest.json`
- `bootstrap/` — petit programme installé (MSI/DMG/DEB) qui télécharge le launcher à jour
- `pack/` — le modpack (ignoré par git : publié par `scripts/upload-pack.py`)
- `scripts/` — génération, publication et vérification du modpack

## Dépôt GitHub

Releases (modpack, launcher, installeurs) : `nerduhqboy1337/NerdLauncher`. Pour changer de dépôt :

- `Constants.PACK_REPO` (`src/main/java/fr/nylerp/launcher/config/Constants.java`) — modpack et mises à jour du launcher ;
- `PROD_MANIFEST_URL` / `DEV_MANIFEST_URL` (`bootstrap/src/main/java/fr/nylerp/bootstrap/Bootstrap.java`).

Les scripts lisent `PACK_REPO` directement (ou la variable `NERD_PACK_REPO`).

## Modpack

Le launcher lit un `manifest.json` (chemin, taille, SHA-256 et URL de chaque fichier). Au clic sur
Jouer il retélécharge ce qui manque ou a changé, retire les mods qu'il avait posés et qui ne sont
plus dans la liste, et ne touche pas aux mods ajoutés par le joueur. Les réglages du joueur
(`options.txt`, `servers.dat`, `config/voicechat/`, `config/jei/`…) ne sont posés qu'à la première
installation.

### Depuis une instance CurseForge (le plus simple)

```bash
python scripts/sync-instance.py      # trouve l'instance NeoForge 1.21.1, la recopie dans pack/, génère manifest.json
python scripts/upload-pack.py        # publie dans la release pack-latest (jeton : GH_TOKEN ou `gh auth login`)
python scripts/verify-pack.py        # vérifie que chaque fichier répond, comme chez un joueur
```

`--instance "<dossier>"` choisit l'instance si la détection se trompe.

### À la main

Pose mods, configs et resource packs dans `pack/` (même arborescence que le dossier du jeu), puis
lance `python scripts/generate-manifest.py` et `python scripts/upload-pack.py`. La génération
refuse un jar qui n'est qu'un mod Fabric.

### Sans GitHub (ton propre serveur web)

```bash
python scripts/generate-manifest.py --base-url https://exemple.fr/pack/
```

Copie le contenu de `pack/` et `manifest.json` à cette adresse, puis indique
`https://exemple.fr/pack/manifest.json` dans le launcher (Paramètres › Modpack › Source du
manifeste) ou comme valeur par défaut dans `Constants.defaultManifestUrl()`.

## Publication du launcher

- tag `payload-X.Y.Z` → workflow `payload.yml` : construit le jar et met à jour la release `payload-latest` lue par le bootstrap ;
- tag `vX.Y.Z` → workflow `bootstrap.yml` : installeurs Windows, macOS et Linux.

## Serveur

- Adresse de jeu : `5.180.34.96:10705`
- Carte : http://5.180.34.96:10706
- Loader : NeoForge 21.1.268 pour Minecraft 1.21.1
