#!/usr/bin/env python3
"""
Génère manifest.json à partir du dossier pack/ (Nerd Launcher, NeoForge).

Le manifeste liste chaque fichier que le launcher pose dans le dossier du jeu du joueur, avec sa
taille, son SHA-256 et son URL. Au clic sur Jouer, le launcher retélécharge seulement ce qui
manque ou a changé, et retire les mods qu'il avait posés et qui ne sont plus dans la liste.

Deux façons d'héberger le pack :

  1. Release GitHub (défaut) : les fichiers vont dans la release `pack-latest` du dépôt
     (PACK_REPO de Constants.java, ou --repo). Publier ensuite avec scripts/upload-pack.py.
         python scripts/generate-manifest.py
         python scripts/upload-pack.py

  2. Ton propre serveur web : --base-url donne l'adresse où le CONTENU de pack/ sera servi tel
     quel (mêmes sous-dossiers). Copie ensuite pack/ et manifest.json à cette adresse, et mets
     <base-url>/manifest.json dans le launcher (Paramètres › Modpack › Source du manifeste).
         python scripts/generate-manifest.py --base-url https://exemple.fr/pack/

Le pack doit être un pack NeoForge : un jar de mods/ qui n'est QUE Fabric fait échouer la
génération (--forcer pour passer outre).
"""
import argparse
import datetime as _dt
import json
import pathlib
import sys
import urllib.parse
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import _nerdpack as pk  # noqa: E402


def jars_fabric_seulement(pack: pathlib.Path):
    """Jars de mods/ qui déclarent un mod Fabric/Quilt mais aucun mod NeoForge/Forge."""
    suspects = []
    mods = pack / "mods"
    if not mods.is_dir():
        return suspects
    for jar in sorted(mods.glob("*.jar")):
        try:
            with zipfile.ZipFile(jar) as z:
                noms = set(z.namelist())
        except (zipfile.BadZipFile, OSError):
            suspects.append((jar.name, "jar illisible"))
            continue
        neo = "META-INF/neoforge.mods.toml" in noms or "META-INF/mods.toml" in noms
        fabric = "fabric.mod.json" in noms or "quilt.mod.json" in noms
        if fabric and not neo:
            suspects.append((jar.name, "mod Fabric"))
    return suspects


def main():
    ap = argparse.ArgumentParser(description="Génère manifest.json depuis pack/.")
    ap.add_argument("--pack", type=pathlib.Path, default=pk.PACK, help="dossier du pack (défaut : pack/)")
    ap.add_argument("--out", type=pathlib.Path, default=pk.MANIFEST, help="manifeste à écrire (défaut : manifest.json)")
    ap.add_argument("--repo", default=pk.depot_par_defaut(), help="dépôt GitHub propriétaire/nom (défaut : PACK_REPO)")
    ap.add_argument("--release", default=pk.TAG, help="tag de la release GitHub (défaut : pack-latest)")
    ap.add_argument("--base-url", default=None, help="héberger ailleurs : URL où le contenu de pack/ est servi")
    ap.add_argument("--mc", default=pk.version_mc(), help="version de Minecraft (défaut : MC_VERSION)")
    ap.add_argument("--loader-version", default=pk.version_neoforge(), help="version de NeoForge (défaut : NEOFORGE_VERSION)")
    ap.add_argument("--premiere-install", action="append", default=[], metavar="PREFIXE",
                    help="chemin (ou début de chemin) posé une seule fois puis laissé au joueur ; répétable")
    ap.add_argument("--forcer", action="store_true", help="publier malgré des mods Fabric dans mods/")
    args = ap.parse_args()

    pack = args.pack.expanduser().resolve()
    if not pack.is_dir():
        sys.exit(f"ERREUR : le dossier {pack} n'existe pas.")

    if args.base_url:
        base = args.base_url if args.base_url.endswith("/") else args.base_url + "/"
        if not base.lower().startswith(("http://", "https://")):
            sys.exit("ERREUR : --base-url doit commencer par http:// ou https://")
        url_de = lambda chemin: base + urllib.parse.quote(chemin)
    else:
        if pk.depot_non_configure(args.repo):
            sys.exit("ERREUR : aucun dépôt GitHub configuré (YOUR-USER/NerdLauncher).\n"
                     "  Renseigne PACK_REPO dans Constants.java, ou passe --repo propriétaire/nom,\n"
                     "  ou héberge le pack ailleurs avec --base-url.")
        url_de = lambda chemin: (f"https://github.com/{args.repo}/releases/download/"
                                 f"{args.release}/{pk.nom_asset(chemin)}")

    suspects = jars_fabric_seulement(pack)
    if suspects:
        print("Mods incompatibles avec NeoForge dans mods/ :", file=sys.stderr)
        for nom, pourquoi in suspects:
            print(f"  - {nom} ({pourquoi})", file=sys.stderr)
        if not args.forcer:
            sys.exit("ERREUR : retire-les du pack (ou relance avec --forcer).")

    fichiers, vus = [], {}
    for fichier, chemin in pk.fichiers_du_pack(pack):
        if not args.base_url:
            asset = pk.nom_asset(chemin)
            if asset in vus:
                sys.exit(f"ERREUR : « {chemin} » et « {vus[asset]} » donnent le même nom de fichier "
                         f"sur GitHub ({asset}). Renomme l'un des deux.")
            vus[asset] = chemin
        entree = {
            "path":   chemin,
            "sha256": pk.sha256(fichier),
            "size":   fichier.stat().st_size,
            "url":    url_de(chemin),
        }
        if pk.premiere_install(chemin, args.premiere_install):
            entree["firstInstallOnly"] = True
        fichiers.append(entree)

    if not fichiers:
        sys.exit(f"ERREUR : {pack} ne contient aucun fichier à publier.")
    if not args.base_url and len(fichiers) + 1 > pk.LIMITE_ASSETS_GITHUB:
        sys.exit(f"ERREUR : {len(fichiers)} fichiers + manifest.json dépassent la limite GitHub de "
                 f"{pk.LIMITE_ASSETS_GITHUB} fichiers par release. Zippe les gros dossiers "
                 f"(resourcepacks, shaderpacks) ou héberge le pack avec --base-url.")

    manifeste = {
        "version":   _dt.datetime.now(_dt.timezone.utc).strftime("%Y.%m.%d-%H%M%S"),
        "mcVersion": args.mc,
        "loader":    {"type": "neoforge", "version": args.loader_version},
        "files":     fichiers,
    }
    out = args.out.expanduser().resolve()
    out.write_text(json.dumps(manifeste, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    total = sum(f["size"] for f in fichiers)
    mods = sum(1 for f in fichiers if f["path"].startswith("mods/"))
    garde = sum(1 for f in fichiers if f.get("firstInstallOnly"))
    print(f"{out} écrit : {len(fichiers)} fichiers ({mods} mods, {total / 1048576:.1f} Mo), "
          f"{garde} posés une seule fois. NeoForge {args.loader_version}, Minecraft {args.mc}.")
    if args.base_url:
        print(f"Copie le contenu de {pack} et {out.name} vers {base}, puis mets "
              f"{base}manifest.json comme source du manifeste dans le launcher.")


if __name__ == "__main__":
    main()
