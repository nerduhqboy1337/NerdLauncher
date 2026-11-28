#!/usr/bin/env python3
"""Vérifie que CHAQUE URL du manifeste publié répond HTTP 200, sans jeton, exactement comme le
launcher d'un joueur. Un envoi interrompu peut laisser une release incomplète : les joueurs
voient alors « Mise à jour échouée » ou se font refuser par le serveur (mods manquants).

À lancer après chaque publication, ou au moindre doute :

    python scripts/verify-pack.py              # toutes les URL
    python scripts/verify-pack.py --sha        # + télécharge tout et vérifie les SHA-256 (long)
    python scripts/verify-pack.py --manifest-url https://exemple.fr/pack/manifest.json

Sort avec le code 1 si au moins une URL est cassée.
"""
import argparse
import concurrent.futures
import hashlib
import json
import pathlib
import sys
import time
import urllib.error
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import _nerdpack as pk  # noqa: E402

AGENT = "NerdLauncher-verify-pack"


def fetch(url, full=False):
    """GET sans authentification (= vue joueur). 3 tentatives sur erreur réseau."""
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": AGENT})
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.status, (r.read() if full else r.read(32))
        except urllib.error.HTTPError as e:
            return e.code, b""
        except Exception:
            if attempt == 2:
                return "ERR", b""
            time.sleep(2)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sha", action="store_true",
                    help="Télécharger chaque fichier en entier et vérifier son SHA-256")
    ap.add_argument("--manifest-url", default=None,
                    help="manifeste à vérifier (défaut : release pack-latest de PACK_REPO)")
    args = ap.parse_args()
    if args.manifest_url:
        manifest_url = args.manifest_url
    else:
        depot = pk.depot_par_defaut()
        if pk.depot_non_configure(depot):
            sys.exit("ERREUR : renseigne PACK_REPO dans Constants.java ou passe --manifest-url.")
        manifest_url = f"https://github.com/{depot}/releases/download/{pk.TAG}/manifest.json"
    # paramètre anti-cache, comme le launcher
    manifest_url += ("&" if "?" in manifest_url else "?") + "t=%d" % time.time()

    st, _ = fetch(manifest_url)
    if st != 200:
        print(f"FATAL: manifest.json lui-même en HTTP {st}", file=sys.stderr)
        sys.exit(1)
    with urllib.request.urlopen(
            urllib.request.Request(manifest_url, headers={"User-Agent": AGENT}),
            timeout=60) as r:
        manifest = json.loads(r.read().decode())
    files = manifest["files"]
    print(f"manifest version={manifest.get('version')} — {len(files)} fichiers")

    def check(entry):
        st, data = fetch(entry["url"], full=args.sha)
        if st != 200:
            return (entry["path"], f"HTTP {st}")
        if args.sha:
            sha = hashlib.sha256(data).hexdigest()
            if entry.get("sha256") and sha.lower() != entry["sha256"].lower():
                return (entry["path"], "SHA-256 KO")
        return None

    bad = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=20) as ex:
        for i, res in enumerate(ex.map(check, files), 1):
            if res:
                bad.append(res)
            if i % 200 == 0 or i == len(files):
                print(f"  {i}/{len(files)} — cassés: {len(bad)}")

    if bad:
        print(f"\n{len(bad)} URL(s) CASSÉE(S) :", file=sys.stderr)
        for path, why in bad:
            print(f"  {why}  {path}", file=sys.stderr)
        sys.exit(1)
    print("\nOK — toutes les URLs du manifest répondent 200"
          + (" et tous les SHA matchent" if args.sha else ""))


if __name__ == "__main__":
    main()
