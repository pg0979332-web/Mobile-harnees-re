#!/usr/bin/env python3
"""Download seed packages (+ dependencies) from the official Termux repo, repack each .deb for
com.taizen, and write a flat apt repo (Packages.gz) into OUT_DIR.

  build_mirror.py OUT_DIR pkg1 pkg2 ...
Env: TERMUX_REPO (default https://packages.termux.dev/apt/termux-main)
"""
import gzip, os, re, subprocess, sys, urllib.request
sys.path.insert(0, os.path.dirname(__file__))
import repack

REPO = os.environ.get("TERMUX_REPO", "https://packages.termux.dev/apt/termux-main").rstrip("/")
ARCH = os.environ.get("TERMUX_ARCH", "aarch64")


def fetch(url):
    with urllib.request.urlopen(url, timeout=120) as r:
        return r.read()


def parse_index(text):
    pkgs = {}
    for block in text.split("\n\n"):
        f = dict(re.findall(r"^([A-Za-z-]+): (.*)$", block, re.M))
        if "Package" in f:
            pkgs[f["Package"]] = f
    return pkgs


def deps_of(f):
    out = []
    for field in ("Pre-Depends", "Depends"):
        for part in f.get(field, "").split(","):
            first = part.split("|")[0].strip()
            name = re.sub(r"\s*\(.*\)", "", first).strip()
            if name:
                out.append(name)
    return out


def load_index(url, dist, comp):
    last = None
    for name in ("Packages.xz", "Packages.gz", "Packages"):
        try:
            raw = fetch(f"{url}/dists/{dist}/{comp}/binary-{ARCH}/{name}")
            if name.endswith(".xz"):
                import lzma; raw = lzma.decompress(raw)
            elif name.endswith(".gz"):
                raw = gzip.decompress(raw)
            return parse_index(raw.decode("utf8", "replace"))
        except Exception as e:  # noqa: BLE001
            last = e
    raise RuntimeError(f"index {url} {dist}/{comp} failed: {last}")


def main():
    out, seeds = sys.argv[1], sys.argv[2:]
    os.makedirs(out, exist_ok=True)
    # (url, dist, component); the glibc repo carries glibc + glibc-runner (needed to run Claude Code's glibc binary)
    repos = [(REPO, "stable", "main")]
    for spec in filter(None, os.environ.get("TAIZEN_EXTRA_REPOS", "https://packages.termux.dev/apt/termux-glibc|glibc|stable").split(";")):
        url, dist, comp = spec.split("|")
        repos.append((url.rstrip("/"), dist, comp))
    idx = {}
    for i, (url, dist, comp) in enumerate(repos):
        try:
            for name, f in load_index(url, dist, comp).items():
                f["_repo"] = url
                idx.setdefault(name, f)
        except Exception as e:  # noqa: BLE001
            if i == 0:
                sys.exit(str(e))
            print("WARNING extra repo skipped:", e)
    todo, seen = list(seeds), set()
    while todo:
        n = todo.pop()
        if n in seen:
            continue
        seen.add(n)
        if n not in idx:
            print("skip (not in repo / virtual):", n); continue
        todo += deps_of(idx[n])
    print(len(seen), "packages in closure")
    tmp = os.path.join(out, "_orig"); os.makedirs(tmp, exist_ok=True)
    for n in sorted(seen):
        if n not in idx:
            continue
        fn = idx[n]["Filename"]
        orig = os.path.join(tmp, os.path.basename(fn))
        with open(orig, "wb") as f:
            f.write(fetch(f"{idx[n]['_repo']}/{fn}"))
        repack.repack_deb(orig, os.path.join(out, os.path.basename(fn)))
        os.remove(orig)
    os.rmdir(tmp)
    with open(os.path.join(out, "Packages"), "wb") as f:
        f.write(subprocess.run(["dpkg-scanpackages", "-m", out, "/dev/null"], check=True,
                               capture_output=True).stdout)
    p = open(os.path.join(out, "Packages")).read().replace(out.rstrip("/") + "/", "")
    open(os.path.join(out, "Packages"), "w").write(p)
    with open(os.path.join(out, "Packages.gz"), "wb") as f:
        f.write(gzip.compress(p.encode()))
    print("repo ready:", out)


main()
