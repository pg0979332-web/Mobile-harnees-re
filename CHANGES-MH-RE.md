# Mobile Harness RE — Phase 1 changes

1. `applicationId = com.taizen` (10 chars == `com.termux`). Namespace/Kotlin packages unchanged.
2. Workspaces: `WorkspacePaths` -> `/storage/emulated/0/mobile-harness-re/workspace/<project>`
   (falls back to internal storage if access is not granted; existing projects keep resolving where they are).
   Manifest: MANAGE_EXTERNAL_STORAGE, READ/WRITE_EXTERNAL_STORAGE, requestLegacyExternalStorage.
   MainActivity asks for the access once on first launch.
3. `tools/taizen/repack.py` — retargets official Termux bootstrap / .deb files to `/data/data/com.taizen`.
4. `tools/taizen/build_mirror.py` — builds a patched apt repo (flat, Packages.gz).
5. `.github/workflows/taizen-bootstrap.yml` — runs 3+4 on GitHub, publishes the mirror on Pages and
   uploads `bootstrap-taizen-aarch64.zip` as an artifact.

## First thing to test on the phone (Phase 2 spike)
Extract `bootstrap-taizen-aarch64.zip` into `/data/data/com.taizen/files/usr`, then run `usr/bin/bash`
with `PREFIX=/data/data/com.taizen/files/usr`, then `apt update && apt install nodejs`.
If that works, the rest of the plan (Termux terminal modules, PRoot removal) is safe to build on.

## Known limits (not yet verified)
- Workflow + mirror downloader were not run here (no network in the build sandbox): fix-ups may be needed.
- `[trusted=yes]` mirror = unsigned; fine for personal use, add a GPG key before sharing.
- `termux-am`/Termux:API style helpers refer to `com.termux` activities and will not work as-is.

# Phase 2 (this drop): Termux terminal + motion kit
- Modules `:terminal-emulator` (NDK, libtermux.so) and `:terminal-view` from your Termux/AndroidIDE zip, stripped of IDE dependencies.
- `terminal/TaizenBootstrap.kt` installs the patched bootstrap into `<filesDir>/usr` (asset or download).
  Set the URL: `-PtaizenBootstrapUrl=https://github.com/<you>/<repo>/releases/download/taizen-bootstrap/bootstrap-taizen-aarch64.zip`
  (repo must be public) or drop `bootstrap-taizen-aarch64.zip` into `app/src/main/assets/`.
- `terminal/TaizenTerminals.kt` keeps shells alive; `TaizenTerminals.exec(key, cmd)` types a command into a live
  session so the user sees agent commands in the terminal (agent wiring comes next).
- `ui/TaizenTerminalScreen.kt` replaces both terminal screens (project tab + quick sheet): animated installer,
  pulsing status, extra-keys row (ESC/TAB/CTRL/ALT/arrows/…) and ASCII banner via `~/.bashrc`.
- `ui/motion/MotionKit.kt`: pressScale, PulseDot, TypewriterText, StaggeredEnter, GlowProgressBar, ShimmerBox — reuse anywhere.

## Still PRoot (next phases)
Agent runtimes (Claude/DSH bridges), AI-provider speed work, Shizuku/root, GitHub scopes, Flutter preview, cloud APK build.

# APK build on GitHub (no Android Studio needed)
1. Push this folder to a GitHub repo (Settings > Actions > General: allow read/write permissions for workflows).
2. Actions > `taizen-bootstrap` > Run workflow  (publishes the patched bootstrap; also enable Pages: Settings > Pages > Source = GitHub Actions).
3. Actions > `build-apk` > Run workflow. Download `mobile-harness-re.apk` from the run's Artifacts or Releases > apk-latest.
   - proot / libandroid-shmem sources are fetched automatically (they were empty submodules in the zip).
   - Optional secret `DEBUG_KEYSTORE_B64` (base64 of a debug.keystore) keeps the signature stable so APKs update in place.
Also fixed: CMake `_PATH_TMP` and install scripts now use `com.taizen`.

# Phase 3: agents run on the Termux prefix (no PRoot)
- `runtime/TaizenRuntime.kt`: guest-root symlink layout (`taizen-root/{root,usr,bin,etc,tmp,opt}`, `$PREFIX/local/*`),
  guest->host path rewriting (argv, env, generated MCP configs), PRoot-style binds as symlinks.
- `RuntimeInstaller`: every PRoot launch goes through `process()`; with `USE_TAIZEN_RUNTIME` (default on) it spawns natively
  with the Termux environment. Core install = `apt-get install nodejs git python ripgrep ... glibc glibc-runner` from the mirror.
- Claude Code: official linux-arm64 (glibc) binary + `grun` wrapper (`$PREFIX/lib/taizen/claude-native`).
- `tools/taizen/build_mirror.py` also mirrors the Termux glibc repo (`TAIZEN_EXTRA_REPOS`).
- Fallback to the old runtime: build with `-PlegacyProot=true`.

## Not supported yet in the Termux runtime
- DeepSeek Harness and Antigravity (their bundles are glibc/PRoot-specific) -> clear error message.
- On-device Android/Gradle builds (`DevStack.ANDROID`) -> use the GitHub Actions cloud build.
- On-device REA npm path is only mapped, not verified.

## Verify first on the phone
`claude --version` in the terminal after the first agent run; if `grun` is missing run `apt install glibc-runner`.


# CI build-apk fix
- `.github/workflows/build-apk.yml`: removed `android-actions/setup-android@v3` (failed with `Failed to find package 'tools'` on GitHub Actions) and configured `ANDROID_HOME` / `cmdline-tools` PATH directly from the runner's preinstalled Android SDK.
- `.github/workflows/taizen-bootstrap.yml`: made GitHub Pages deploy steps conditional on `configure-pages` succeeding so the `taizen-bootstrap` release still publishes on private repos where Pages is unavailable.
- `.github/workflows/taizen-bootstrap.yml`: fixed SIGPIPE (exit 141) in `Download latest official bootstrap` by querying `releases?per_page=30` with jq index `[0]` instead of `--paginate | head -1` under `pipefail`.
- `tools/taizen/repack.py`: normalized `DEBIAN/` maintainer script permissions (`0755` when outside `0555..0775`) so `dpkg-deb` on Ubuntu 26.04 accepts Termux packages like `coreutils`.
- `tools/taizen/repack.py`: filtered `DEBIAN/conffiles` to drop missing/malformed entries (e.g. `glibc` `gai.conf,`) rejected by `dpkg-deb` on Ubuntu 26.04.


# Classic Terminal + Android Code Studio UI
- Synced `mobile-harness-re-classic-terminal.zip` (liquid-glass bar, terminal tabs, updated `AGENTS.md`/`NOTICE.md`/`README.md`, `SettingsScreenModern.kt`, `MotionKit.kt`).
- `ui/theme/Theme.kt`: switched dark & light Material 3 schemes to Android Code Studio BlueWave palette (`#1B1B1F` surface, `#B1C5FF` primary, `#304578` primaryContainer, `#FEFBFF` / `#485D92` light).
- `ui/PocketDevApp.kt`: redesigned `ProjectsScreen` with Android Code Studio's `CenterAlignedTopAppBar`, centered hero header, stacked `56.dp` `StudioActionRow` cards, `12.dp` `ProjectCard` surfaces, and IDE toolbar divider in `ProjectWorkspace`.
- `.github/workflows/build-apk.yml`: added `apksigner` signing step using GitHub Actions Secrets (`SIGNING_KEYSTORE_B64`, `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`).
