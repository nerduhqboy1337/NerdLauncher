"""Pièces communes aux scripts du modpack (génération, publication, vérification).

Une seule définition du nom des fichiers publiés, de la liste des fichiers du pack et des valeurs
par défaut : generate-manifest.py écrit les URL, upload-pack.py pose les fichiers à ces URL, et
les deux ne peuvent pas diverger.

Les valeurs par défaut (dépôt, version de Minecraft, version de NeoForge) sont lues dans
Constants.java pour rester alignées sur le launcher. NERD_PACK_REPO surcharge le dépôt.
"""
import hashlib
import os
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
PACK = ROOT / "pack"
MANIFEST = ROOT / "manifest.json"
CONSTANTS = ROOT / "src" / "main" / "java" / "fr" / "nylerp" / "launcher" / "config" / "Constants.java"

TAG = "pack-latest"
LIMITE_ASSETS_GITHUB = 1000  # au-delà, GitHub répond 422 sur la release

# Fichiers que le joueur règle en jeu : posés à la première installation, jamais écrasés ensuite.
PREMIERE_INSTALL_NOMS = {"options.txt", "optionsof.txt", "optionsshaders.txt", "servers.dat"}
PREMIERE_INSTALL_PREFIXES = (
    "config/voicechat/",        # Simple Voice Chat : micro, volumes, appuyer-pour-parler
    "config/jei/",              # favoris et filtres JEI
    "config/iris.properties",   # shader choisi
    "config/iris/",
    "config/xaerominimap.txt",  # réglages de minimap
    "config/xaeroworldmap.txt",
)


def _constante(nom: str, defaut: str) -> str:
    try:
        m = re.search(r'\b%s\s*=\s*"([^"]*)"' % re.escape(nom), CONSTANTS.read_text(encoding="utf-8"))
        return m.group(1) if m else defaut
    except OSError:
        return defaut


def depot_par_defaut() -> str:
    return os.environ.get("NERD_PACK_REPO") or _constante("PACK_REPO", "YOUR-USER/NerdLauncher")


def depot_non_configure(depot: str) -> bool:
    return "YOUR-USER" in depot


def version_mc() -> str:
    return _constante("MC_VERSION", "1.21.1")


def version_neoforge() -> str:
    return _constante("NEOFORGE_VERSION", "21.1.268")


def nom_asset(chemin: str) -> str:
    """Nom du fichier dans la release GitHub. Les releases n'ont pas de dossiers (`/` devient
    `__`) et GitHub remplace tout caractère hors [A-Za-z0-9._-] par `.`, refuse les points
    doublés ou finaux : on applique la même règle pour que l'URL écrite tombe juste."""
    plat = chemin.replace("\\", "/").replace("/", "__")
    sur = re.sub(r"[^A-Za-z0-9._\-]+", ".", plat)
    sur = re.sub(r"\.{2,}", ".", sur)
    return sur.strip(".")


def fichiers_du_pack(pack: pathlib.Path):
    """(fichier, chemin relatif en /) de chaque fichier à publier, dans un ordre stable.
    Ignorés : tout ce qui est sous un dossier ou fichier caché, README.md, les fichiers vides
    (GitHub refuse les assets de 0 octet)."""
    for p in sorted(pack.rglob("*")):
        if not p.is_file():
            continue
        rel = p.relative_to(pack)
        if any(part.startswith(".") for part in rel.parts):
            continue
        if rel.name.lower() == "readme.md" or p.stat().st_size == 0:
            continue
        yield p, rel.as_posix()


def premiere_install(chemin: str, prefixes_en_plus=()) -> bool:
    nom = chemin.rsplit("/", 1)[-1]
    return nom in PREMIERE_INSTALL_NOMS or any(
        chemin.startswith(p) for p in (*PREMIERE_INSTALL_PREFIXES, *prefixes_en_plus))


def sha256(fichier: pathlib.Path) -> str:
    h = hashlib.sha256()
    with fichier.open("rb") as f:
        for bloc in iter(lambda: f.read(1024 * 256), b""):
            h.update(bloc)
    return h.hexdigest()
