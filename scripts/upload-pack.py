#!/usr/bin/env python3
"""
Publie pack/ et manifest.json dans la release GitHub `pack-latest` du dépôt du launcher.

    python scripts/generate-manifest.py
    python scripts/upload-pack.py

Les fichiers envoyés sont exactement ceux que nomme manifest.json : chacun est relu dans pack/
et son SHA-256 comparé au manifeste avant l'envoi. Un pack modifié après la génération est donc
refusé au lieu de publier des fichiers que les launchers rejetteraient.

Jeton GitHub (droit « Contents: write » sur le dépôt), dans cet ordre :
  variable GH_TOKEN ou GITHUB_TOKEN, fichier ~/.config/nerd-launcher/gh-token, `gh auth token`.

La release est supprimée puis recréée : pendant les quelques secondes de l'envoi, un launcher qui
démarre ne trouve pas le manifeste et joue avec celui qu'il a en cache.
"""
import argparse
import concurrent.futures as cf
import json
import os
import pathlib
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import _nerdpack as pk  # noqa: E402

DIST = pk.ROOT / "pack-dist"
TOKEN_FILE = pathlib.Path.home() / ".config" / "nerd-launcher" / "gh-token"
REPO = pk.depot_par_defaut()
TAG = pk.TAG


def token() -> str:
    for var in ("GH_TOKEN", "GITHUB_TOKEN"):
        if os.environ.get(var, "").strip():
            return os.environ[var].strip()
    if TOKEN_FILE.is_file():
        return TOKEN_FILE.read_text(encoding="utf-8").strip()
    try:
        out = subprocess.run(["gh", "auth", "token"], capture_output=True, text=True, timeout=20)
        if out.returncode == 0 and out.stdout.strip():
            return out.stdout.strip()
    except (OSError, subprocess.SubprocessError):
        pass
    sys.exit(f"ERREUR : aucun jeton GitHub. Mets-le dans GH_TOKEN, dans {TOKEN_FILE}, "
             f"ou connecte la CLI gh (gh auth login).")


def api(method, url, tk, data=None, content_type="application/json"):
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Authorization", f"token {tk}")
    req.add_header("Accept", "application/vnd.github+json")
    if data is not None:
        req.add_header("Content-Type", content_type)
        req.add_header("Content-Length", str(len(data)))
    with urllib.request.urlopen(req) as r:
        body = r.read()
        return json.loads(body) if body else {}


def preparer(manifeste_path: pathlib.Path, pack: pathlib.Path, dist: pathlib.Path) -> int:
    """Copie dans dist/ chaque fichier du manifeste sous son nom d'asset, après avoir vérifié
    qu'il vise bien cette release et que son contenu n'a pas changé depuis la génération."""
    manifeste = json.loads(manifeste_path.read_text(encoding="utf-8"))
    prefixe = f"https://github.com/{REPO}/releases/download/{TAG}/"
    if dist.exists():
        shutil.rmtree(dist)
    dist.mkdir(parents=True)
    erreurs = []
    for e in manifeste.get("files", []):
        chemin, url = e["path"], e.get("url", "")
        if not url.startswith(prefixe):
            sys.exit(f"ERREUR : manifest.json pointe ailleurs que {prefixe}\n  ({chemin} → {url})\n"
                     f"  Regénère-le pour ce dépôt, ou héberge-le toi-même (--base-url) sans ce script.")
        source = pack / chemin
        if not source.is_file():
            erreurs.append(f"absent de pack/ : {chemin}")
            continue
        if pk.sha256(source) != e["sha256"].lower():
            erreurs.append(f"modifié depuis la génération : {chemin}")
            continue
        shutil.copy2(source, dist / url[len(prefixe):])
    if erreurs:
        for m in erreurs[:25]:
            print("  " + m, file=sys.stderr)
        sys.exit(f"ERREUR : {len(erreurs)} fichier(s) ne correspondent pas au manifeste. "
                 f"Relance scripts/generate-manifest.py.")
    shutil.copy2(manifeste_path, dist / "manifest.json")
    return len(list(dist.iterdir()))


def supprimer_release(tk, tag):
    # Toutes les releases sont listées : l'accès par tag ne renvoie pas les BROUILLONS, et GitHub
    # transforme une release en brouillon quand son tag disparaît. Un brouillon oublié garderait
    # les fichiers hors ligne pendant que l'URL publique répond 404.
    try:
        for r in api("GET", f"https://api.github.com/repos/{REPO}/releases?per_page=100", tk):
            if r.get("tag_name") == tag:
                api("DELETE", f"https://api.github.com/repos/{REPO}/releases/{r['id']}", tk)
                print(f"  Release supprimée (id={r['id']}, brouillon={r.get('draft')})")
    except urllib.error.HTTPError as e:
        if e.code != 404:
            raise
    try:
        api("DELETE", f"https://api.github.com/repos/{REPO}/git/refs/tags/{tag}", tk)
        print(f"  Tag {tag} supprimé")
    except urllib.error.HTTPError as e:
        if e.code not in (404, 422):
            raise


def creer_release(tk, tag):
    body = json.dumps({
        "tag_name":   tag,
        "name":       "Modpack (dernier)",
        "body":       f"Publié le {time.strftime('%Y-%m-%d %H:%M UTC', time.gmtime())}. "
                      f"Le launcher lit manifest.json ; ne pas télécharger à la main.",
        "draft":      False,
        # Prérelease : /releases/latest (mise à jour du launcher) doit rester sur les tags v*.
        "prerelease": True,
    }).encode()
    r = api("POST", f"https://api.github.com/repos/{REPO}/releases", tk, body)
    print(f"  Release créée (id={r['id']})")
    return r["id"]


def envoyer(tk, release_id: int, fichier: pathlib.Path):
    data = fichier.read_bytes()
    url = (f"https://uploads.github.com/repos/{REPO}/releases/{release_id}/assets"
           f"?name={urllib.request.quote(fichier.name)}")
    req = urllib.request.Request(url, data=data, method="POST")
    req.add_header("Authorization", f"token {tk}")
    req.add_header("Content-Type", "application/octet-stream")
    req.add_header("Content-Length", str(len(data)))
    with urllib.request.urlopen(req) as r:
        return fichier.name, r.status


def publier(tk, dist: pathlib.Path):
    assets = sorted(dist.iterdir())
    total = len(assets)
    if total > pk.LIMITE_ASSETS_GITHUB:
        sys.exit(f"ERREUR : {total} fichiers > limite GitHub de {pk.LIMITE_ASSETS_GITHUB} par release.")

    print(f"Release {TAG} de {REPO} : {total} fichiers")
    supprimer_release(tk, TAG)
    time.sleep(3)  # GitHub a parfois besoin d'un instant pour libérer le tag
    rid = creer_release(tk, TAG)

    erreurs = []

    def tache(f):
        try:
            return envoyer(tk, rid, f)
        except Exception as e:  # noqa: BLE001 — repris par la vérification ci-dessous
            erreurs.append((f.name, str(e)))
            return None

    # Le manifeste part en dernier : un launcher ne le voit qu'une fois tous les fichiers en ligne.
    fichiers = [f for f in assets if f.name != "manifest.json"]
    print(f"  Envoi de {len(fichiers)} fichiers")
    with cf.ThreadPoolExecutor(max_workers=8) as ex:
        for n, _ in enumerate(cf.as_completed([ex.submit(tache, f) for f in fichiers]), 1):
            if n % 25 == 0 or n == len(fichiers):
                print(f"   {n}/{len(fichiers)}")

    # GitHub renvoie parfois un succès sans garder le fichier : on liste ce qui est vraiment là
    # (par pages de 100) et on renvoie ce qui manque.
    def rid_par_tag():
        return api("GET", f"https://api.github.com/repos/{REPO}/releases/tags/{TAG}", tk)["id"]

    def presents(vrid):
        noms, page = set(), 1
        while True:
            lot = api("GET", f"https://api.github.com/repos/{REPO}/releases/{vrid}/assets?per_page=100&page={page}", tk)
            noms |= {a["name"] for a in lot}
            if len(lot) < 100:
                return noms
            page += 1

    time.sleep(2)
    vrid = rid_par_tag()
    for tentative in range(5):
        deja = presents(vrid)  # une seule lecture par tour (sinon des milliers d'appels d'API)
        manquants = [f for f in fichiers if f.name not in deja]
        if not manquants:
            break
        print(f"   {len(manquants)} manquants, nouvel envoi ({tentative + 1}/5)")
        for f in manquants:
            try:
                envoyer(tk, vrid, f)
            except Exception as e:  # noqa: BLE001
                erreurs.append((f.name, str(e)))
        time.sleep(3)
        vrid = rid_par_tag()

    deja = presents(vrid)
    manquants = [f.name for f in fichiers if f.name not in deja]
    if manquants:
        for n in manquants[:25]:
            print(f"  {n}", file=sys.stderr)
        sys.exit(f"ERREUR : {len(manquants)} fichiers toujours absents ; manifest.json n'a PAS été "
                 f"publié (les joueurs gardent l'ancien pack). Relance le script.")

    envoyer(tk, vrid, dist / "manifest.json")
    print(f"  manifest.json publié ; {total} fichiers en ligne.")


def main():
    global REPO
    ap = argparse.ArgumentParser(description="Publie pack/ dans la release pack-latest.")
    ap.add_argument("--repo", default=REPO, help="dépôt GitHub propriétaire/nom (défaut : PACK_REPO)")
    ap.add_argument("--pack", type=pathlib.Path, default=pk.PACK)
    ap.add_argument("--manifest", type=pathlib.Path, default=pk.MANIFEST)
    ap.add_argument("--preparer-seulement", action="store_true",
                    help="préparer pack-dist/ et s'arrêter (rien n'est envoyé)")
    args = ap.parse_args()
    REPO = args.repo
    if pk.depot_non_configure(REPO):
        sys.exit("ERREUR : renseigne PACK_REPO dans Constants.java (ou passe --repo propriétaire/nom).")
    if not args.manifest.is_file():
        sys.exit("ERREUR : manifest.json absent. Lance d'abord scripts/generate-manifest.py.")

    n = preparer(args.manifest.resolve(), args.pack.resolve(), DIST)
    print(f"{n} fichiers prêts dans {DIST}")
    if args.preparer_seulement:
        return
    publier(token(), DIST)
    print(f"Terminé : https://github.com/{REPO}/releases/tag/{TAG}")
    print("Vérifie ce que voient les joueurs : python scripts/verify-pack.py")


if __name__ == "__main__":
    main()
