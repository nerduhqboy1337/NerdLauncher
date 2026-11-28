# pack/ — le modpack Nerds Nations

Ce dossier reproduit le dossier du jeu des joueurs. Son contenu n'est pas versionné (voir
`.gitignore`) : il est publié par `scripts/upload-pack.py`.

```
pack/
├── mods/            # jars NeoForge 1.21.1
├── config/          # configs livrées préréglées
├── defaultconfigs/
├── kubejs/          # si le pack en utilise
├── resourcepacks/   # un .zip par pack
├── shaderpacks/     # un .zip par pack
├── options.txt      # posé à la première installation seulement
└── servers.dat      # idem
```

Remplir automatiquement depuis l'instance CurseForge : `python scripts/sync-instance.py`.
Publier : `python scripts/generate-manifest.py` puis `python scripts/upload-pack.py`.

Retirer un jar de `mods/` le retire chez tous les joueurs à leur prochain clic sur Jouer. Les
autres fichiers (configs…) retirés du pack restent chez les joueurs.
