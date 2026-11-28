#!/usr/bin/env python3
"""
Recopie une instance CurseForge NeoForge dans pack/, puis régénère manifest.json : le pack publié
est exactement celui avec lequel tu joues.

    python scripts/sync-instance.py                          # instance détectée automatiquement
    python scripts/sync-instance.py --instance "C:/…/Instances/Mon pack"
    python scripts/sync-instance.py --base-url https://exemple.fr/pack/   # hébergement perso

Détection : parmi les instances CurseForge (~/curseforge/minecraft/Instances et
~/Documents/curseforge/minecraft/Instances), celles en NeoForge pour la version de Minecraft du
launcher ; s'il y en a plusieurs, celle dont le dossier mods/ a bougé en dernier.

Copié : mods/, config/, defaultconfigs/, kubejs/, fancymenu_data/, global_packs/, options.txt,
servers.dat ; resourcepacks/ et shaderpacks/ (sous-dossiers zippés). Ignoré : mondes, journaux,
captures, caches. pack/ est vidé avant la copie (README.md gardé).
"""
import argparse
import json
import os
import pathlib
import shutil
import stat
import subprocess
import sys
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import _nerdpack as pk  # noqa: E402

DOSSIERS_CF = [
    pathlib.Path.home() / "curseforge" / "minecraft" / "Instances",
    pathlib.Path.home() / "Documents" / "curseforge" / "minecraft" / "Instances",
]
DOSSIERS = ["mods", "config", "defaultconfigs", "kubejs", "fancymenu_data", "global_packs"]
DOSSIERS_ZIPPES = ["resourcepacks", "shaderpacks"]
FICHIERS = ["options.txt", "servers.dat"]
IGNORES = {"crash-reports", "logs", "cache", ".cache", "debug", "backups"}


def lire_instance(instance: pathlib.Path):
    """(version MC, type de loader, version du loader) d'une instance CurseForge, ou None."""
    meta = instance / "minecraftinstance.json"
    try:
        d = json.loads(meta.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    mc = d.get("gameVersion") or ""
    chargeur = d.get("baseModLoader") or {}
    nom = chargeur.get("name") or ""            # « neoforge-21.1.268 », « fabric-0.19.3-26.2 »
    type_, _, reste = nom.partition("-")
    version = chargeur.get("forgeVersion") or reste
    if version.endswith("-" + mc):
        version = version[: -len(mc) - 1]
    return mc, type_.lower(), version


def choisir_instance(mc_voulu: str) -> pathlib.Path:
    candidates = []
    for racine in DOSSIERS_CF:
        if not racine.is_dir():
            continue
        for p in racine.iterdir():
            info = lire_instance(p) if p.is_dir() else None
            if info and info[1] == "neoforge" and info[0] == mc_voulu:
                mods = p / "mods"
                candidates.append((mods.stat().st_mtime if mods.is_dir() else 0, p))
    if not candidates:
        sys.exit(f"ERREUR : aucune instance CurseForge NeoForge {mc_voulu} trouvée dans "
                 f"{', '.join(str(d) for d in DOSSIERS_CF)}. Indique-la avec --instance.")
    candidates.sort(key=lambda c: -c[0])
    if len(candidates) > 1:
        print("Plusieurs instances possibles (la plus récente est prise) :")
        for _, p in candidates:
            print(f"   {p.name}")
    return candidates[0][1]


def vider(pack: pathlib.Path):
    pack.mkdir(parents=True, exist_ok=True)

    def forcer(fonction, chemin, _exc):
        os.chmod(chemin, stat.S_IWRITE | stat.S_IREAD)
        fonction(chemin)

    for enfant in pack.iterdir():
        if enfant.name == "README.md":
            continue
        if enfant.is_dir():
            shutil.rmtree(enfant, onerror=forcer)
        else:
            enfant.unlink()


def copier_dossier(src: pathlib.Path, dst: pathlib.Path):
    def ignorer(_chemin, noms):
        return {n for n in noms
                if n.startswith(".") or n.endswith((".log", ".tmp", ".bak")) or n in IGNORES}
    shutil.copytree(src, dst, ignore=ignorer, dirs_exist_ok=True)


def zipper(src: pathlib.Path, dst: pathlib.Path) -> int:
    """Minecraft lit les packs zippés : un sous-dossier devient un seul .zip plutôt que des
    milliers de fichiers dans la release."""
    dst.mkdir(parents=True, exist_ok=True)
    n = 0
    for enfant in sorted(src.iterdir()):
        if enfant.name.startswith(".") or enfant.name.endswith(".tmp"):
            continue
        if enfant.is_dir():
            with zipfile.ZipFile(dst / (enfant.name + ".zip"), "w", zipfile.ZIP_DEFLATED) as z:
                for f in sorted(enfant.rglob("*")):
                    if f.is_file():
                        z.write(f, f.relative_to(enfant).as_posix())
        else:
            shutil.copy2(enfant, dst / enfant.name)
        n += 1
    return n


def main():
    ap = argparse.ArgumentParser(description="Recopie une instance CurseForge NeoForge dans pack/.")
    ap.add_argument("--instance", type=pathlib.Path, default=None, help="dossier de l'instance CurseForge")
    ap.add_argument("--pack", type=pathlib.Path, default=pk.PACK, help="dossier du pack (défaut : pack/)")
    ap.add_argument("--out", type=pathlib.Path, default=pk.MANIFEST, help="manifeste à écrire")
    ap.add_argument("--repo", default=None, help="transmis à generate-manifest.py")
    ap.add_argument("--base-url", default=None, help="transmis à generate-manifest.py")
    args = ap.parse_args()

    mc_launcher = pk.version_mc()
    instance = (args.instance.expanduser().resolve() if args.instance else choisir_instance(mc_launcher))
    info = lire_instance(instance)
    if info is None:
        sys.exit(f"ERREUR : {instance / 'minecraftinstance.json'} illisible : est-ce une instance CurseForge ?")
    mc, type_, version = info
    print(f"Instance : {instance.name} (Minecraft {mc}, {type_} {version})")
    if type_ != "neoforge":
        sys.exit(f"ERREUR : l'instance est en {type_}, le launcher installe NeoForge.")
    if mc != mc_launcher:
        sys.exit(f"ERREUR : l'instance est en Minecraft {mc}, le launcher en {mc_launcher} (MC_VERSION).")
    if version != pk.version_neoforge():
        print(f"Note : NeoForge {version} dans l'instance, {pk.version_neoforge()} par défaut dans le "
              f"launcher. Le manifeste annonce {version} : c'est celle que les joueurs installeront.")

    pack = args.pack.expanduser().resolve()
    vider(pack)
    for nom in DOSSIERS:
        src = instance / nom
        if src.is_dir():
            copier_dossier(src, pack / nom)
            print(f"  + {nom}/ ({sum(1 for f in (pack / nom).rglob('*') if f.is_file())} fichiers)")
    for nom in DOSSIERS_ZIPPES:
        src = instance / nom
        if src.is_dir() and any(src.iterdir()):
            print(f"  + {nom}/ ({zipper(src, pack / nom)} packs)")
    for nom in FICHIERS:
        if (instance / nom).is_file():
            shutil.copy2(instance / nom, pack / nom)
            print(f"  + {nom}")

    sys.stdout.flush()  # garder l'ordre des messages quand la sortie est redirigée
    cmd = [sys.executable, str(pathlib.Path(__file__).resolve().parent / "generate-manifest.py"),
           "--pack", str(pack), "--out", str(args.out), "--mc", mc, "--loader-version", version]
    if args.repo:
        cmd += ["--repo", args.repo]
    if args.base_url:
        cmd += ["--base-url", args.base_url]
    sys.exit(subprocess.run(cmd).returncode)


if __name__ == "__main__":
    main()
