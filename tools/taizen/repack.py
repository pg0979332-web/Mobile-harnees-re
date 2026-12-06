#!/usr/bin/env python3
"""Re-target official Termux artifacts from /data/data/com.termux to /data/data/com.taizen.

Works because both package names are exactly 10 characters, so every hardcoded path in ELF
binaries, scripts and configs can be replaced in place without changing any offset.

  repack.py bootstrap  IN.zip  OUT.zip [--sources-line "deb [trusted=yes] URL ./"]
  repack.py deb        IN.deb  OUT.deb
"""
import argparse, hashlib, os, shutil, stat, subprocess, sys, tempfile, zipfile

OLD, NEW = "com.termux", "com.taizen"
assert len(OLD) == len(NEW)
PAIRS = [(b"/data/data/" + OLD.encode(), b"/data/data/" + NEW.encode()),
         (b"/data/user/0/" + OLD.encode(), b"/data/user/0/" + NEW.encode())]


def patch_bytes(data: bytes) -> bytes:
    for a, b in PAIRS:
        if a in data:
            data = data.replace(a, b)
    return data


def repack_bootstrap(src, dst, sources_line=None):
    n_changed = 0
    with zipfile.ZipFile(src) as zi, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zo:
        for info in zi.infolist():
            data = zi.read(info.filename)
            if info.is_dir():
                zo.writestr(info, data)
                continue
            new = patch_bytes(data)
            if sources_line and info.filename == "etc/apt/sources.list":
                new = (sources_line + "\n").encode()
            if new != data:
                n_changed += 1
            ni = zipfile.ZipInfo(info.filename, info.date_time)
            ni.compress_type = zipfile.ZIP_DEFLATED
            ni.external_attr = info.external_attr
            zo.writestr(ni, new)
    print(f"bootstrap: {n_changed} entries patched -> {dst}")


def patch_tree(root):
    """Patch a directory tree in place; returns number of files changed."""
    changed = 0
    for dirpath, dirnames, filenames in os.walk(root, followlinks=False):
        for name in filenames:
            path = os.path.join(dirpath, name)
            if os.path.islink(path):
                tgt = os.readlink(path)
                new = patch_bytes(tgt.encode()).decode()
                if new != tgt:
                    os.unlink(path); os.symlink(new, path); changed += 1
                continue
            mode = stat.S_IMODE(os.lstat(path).st_mode)
            with open(path, "rb") as f:
                data = f.read()
            new = patch_bytes(data)
            if new != data:
                os.chmod(path, mode | stat.S_IWUSR)
                with open(path, "wb") as f:
                    f.write(new)
                os.chmod(path, mode); changed += 1
        for name in dirnames:  # symlinked dirs
            path = os.path.join(dirpath, name)
            if os.path.islink(path):
                tgt = os.readlink(path)
                new = patch_bytes(tgt.encode()).decode()
                if new != tgt:
                    os.unlink(path); os.symlink(new, path); changed += 1
    return changed


def rewrite_md5sums(root):
    lines = []
    for dirpath, _, filenames in os.walk(root):
        if os.path.relpath(dirpath, root).split(os.sep)[0] == "DEBIAN":
            continue
        for name in sorted(filenames):
            p = os.path.join(dirpath, name)
            if os.path.islink(p):
                continue
            with open(p, "rb") as f:
                lines.append(f"{hashlib.md5(f.read()).hexdigest()}  {os.path.relpath(p, root)}")
    with open(os.path.join(root, "DEBIAN", "md5sums"), "w") as f:
        f.write("\n".join(sorted(lines, key=lambda l: l.split('  ', 1)[1])) + "\n")


def repack_deb(src, dst):
    work = tempfile.mkdtemp(prefix="repack-")
    try:
        tree = os.path.join(work, "t")
        subprocess.run(["dpkg-deb", "-R", src, tree], check=True)
        old_dir = os.path.join(tree, "data", "data", OLD)
        new_dir = os.path.join(tree, "data", "data", NEW)
        if os.path.isdir(old_dir):
            os.rename(old_dir, new_dir)
        n = patch_tree(tree)
        if os.path.exists(os.path.join(tree, "DEBIAN", "md5sums")):
            rewrite_md5sums(tree)
        debian_dir = os.path.join(tree, "DEBIAN")
        for script in ("preinst", "postinst", "prerm", "postrm", "config"):
            sp = os.path.join(debian_dir, script)
            if os.path.isfile(sp) and not os.path.islink(sp):
                os.chmod(sp, 0o755)
        conffiles_path = os.path.join(debian_dir, "conffiles")
        if os.path.isfile(conffiles_path):
            with open(conffiles_path, "r", encoding="utf-8", errors="replace") as f:
                valid_conffiles = []
                for raw in f:
                    p = raw.strip()
                    if p and os.path.lexists(os.path.join(tree, p.lstrip("/"))):
                        valid_conffiles.append(p)
            if valid_conffiles:
                with open(conffiles_path, "w", encoding="utf-8") as f:
                    f.write("\n".join(valid_conffiles) + "\n")
            else:
                os.remove(conffiles_path)
        subprocess.run(["dpkg-deb", "--root-owner-group", "-Zxz", "-b", tree, dst],
                       check=True, stdout=subprocess.DEVNULL)
        print(f"deb: {os.path.basename(src)}: {n} files patched")
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("kind", choices=["bootstrap", "deb"])
    ap.add_argument("src"); ap.add_argument("dst")
    ap.add_argument("--sources-line")
    a = ap.parse_args()
    repack_bootstrap(a.src, a.dst, a.sources_line) if a.kind == "bootstrap" else repack_deb(a.src, a.dst)
