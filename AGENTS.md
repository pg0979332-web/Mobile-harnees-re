# AGENTS.md — read this first (for AI coding assistants)

Repo: https://github.com/pg0979332-web/Mobile-harnees-re  ·  Owner writes Hinglish (Hindi+English). Reply short and clear; Hinglish is fine.

## What this project is
"Mobile Harness RE": an Android app (Kotlin + Jetpack Compose, ARM64, minSdk 28) that gives an AI coding workspace on the phone.
It is a **fork of Mobile Harness (MIT)** that is being re-built to:
1. use a **Termux-style terminal** (real PTY, no PRoot Ubuntu for the shell),
2. keep workspaces in `/storage/emulated/0/mobile-harness-re/workspace/<project>`,
3. run AI agents (Claude Code first) natively in the Termux prefix,
4. build APKs / NDK code in the cloud with GitHub Actions,
5. have a smooth, animated UI.

## Hard rules (do not break)
- `applicationId` is **`com.taizen`** (exactly 10 chars, same length as `com.termux`). Never change it. Kotlin `namespace` stays `com.jarves.mh`.
- All binaries/packages are patched from `/data/data/com.termux` to `/data/data/com.taizen` **in place** (same length). Never write `com.termux` paths for runtime use.
- `targetSdk` must stay **28** for the non-Play build (executing binaries from app data needs it).
- Do not add new PRoot code. PRoot is legacy (`-PlegacyProot=true` keeps it).
- There is **no local Gradle** in the owner's setup: changes are verified by GitHub Actions (`build-apk`). Keep code compile-safe; after edits, say what the CI log should show.
- Terminal modules (`terminal-emulator`, `terminal-view`) derive from Termux/AndroidIDE → **GPLv3**. Keep `LICENSE` (MIT, upstream) and mention GPL in README.
- Never hardcode secrets/tokens. Tokens go through `ApiKeyVault`.

## Repo map
| Path | What |
|---|---|
| `app/` | main app (namespace `com.jarves.mh`) |
| `terminal-emulator/`, `terminal-view/` | Termux PTY emulator (NDK `libtermux.so`) + `TerminalView` |
| `app/.../terminal/` | `TaizenPrefix` (paths/env), `TaizenBootstrap` (installs patched bootstrap into `filesDir/usr`), `TaizenTerminals` (live sessions, `exec(key, cmd)`), `TaizenTerminalClients` |
| `app/.../ui/TaizenTerminalScreen.kt` | terminal UI (animated installer, extra-keys row). Used by the project Terminal tab and the quick-terminal sheet |
| `app/.../ui/glass/` | liquid-glass UI: `GlassScaffold`, `GlassBottomBar`, `pocketGlass`, `UiPrefs`, vendored `backdrop` lib (credits in `NOTICE.md`) |
| `app/.../ui/motion/MotionKit.kt` | reusable motion: `pressScale`, `PulseDot`, `TypewriterText`, `StaggeredEnter`, `GlowProgressBar`, `ShimmerBox` |
| `app/.../runtime/WorkspacePaths.kt` | single source of truth for workspace dirs (shared storage, falls back to internal) |
| `app/.../runtime/TaizenRuntime.kt` | guest-path → host-path layer so old "guest" code (`/root`, `/usr/local/bin`, `/workspace/<slug>`) works natively |
| `app/.../runtime/RuntimeInstaller.kt` | installer + `process()` choke point. With `BuildConfig.USE_TAIZEN_RUNTIME` (default true) it spawns natively; else PRoot |
| `app/.../runtime/*RuntimeBridge.kt` | Claude / DeepSeek Harness / Antigravity bridges (all launch through `installer.process`) |
| `tools/taizen/repack.py`, `build_mirror.py` | patch Termux bootstrap/.deb files for `com.taizen`; build an apt mirror (also mirrors the Termux glibc repo) |
| `.github/workflows/taizen-bootstrap.yml` | builds patched bootstrap zip (Release `taizen-bootstrap`) + apt mirror on GitHub Pages |
| `.github/workflows/build-apk.yml` | builds `assembleOnlineDebug`, publishes `mobile-harness-re.apk` + update manifest to Release `apk-latest` |
| `CHANGES-MH-RE.md` | running change log — **append to it after every task** |

## How to build / release (owner does this on GitHub)
1. Settings → Actions → Workflow permissions = read & write; Pages source = GitHub Actions.
2. Run `taizen-bootstrap` (once, or when packages change) → Release `taizen-bootstrap` + Pages mirror.
3. Run `build-apk` → APK in Releases → `apk-latest`.
4. Optional secret `DEBUG_KEYSTORE_B64` keeps the signing key stable (APK can update in place).
If a workflow fails, ask the owner to paste the failed step's log, fix the cause, keep changes small.

## Current status
**Done (not yet verified on a phone):** package rename; workspace root + all-files-access request; Termux terminal screen + bootstrap installer; patched-bootstrap/mirror workflows; APK workflow with auto update manifest; agents routed to the Termux prefix (Claude Code via official glibc binary + `grun`).

**First things to verify on the device:**
1. Terminal tab installs the bootstrap and opens `bash` (banner shows).
2. `apt update && apt install nodejs` works (patched mirror). If `.deb` install fails on paths, inspect `tools/taizen/repack.py`.
3. Agent run: `claude --version` works through `grun`; if not, `apt install glibc-runner` and check the wrapper at `$PREFIX/bin/claude`.
4. Workspace folder appears in `/storage/emulated/0/mobile-harness-re/workspace/`.

**Agents in the Termux runtime:** Claude Code (glibc binary via `grun`), DeepSeek Harness (`npm i @deepseek-ai/dsh`), Antigravity (glibc binary via `grun`) are wired but UNVERIFIED on a device. Still unsupported: on-device Android/Gradle builds (use the cloud build).

## TODO (priority order)
1. **Fix whatever the first CI build / phone test breaks** (compile errors, bootstrap/apt path issues).
2. **Agent commands visible in the terminal** (sessions are keyed `"<base>#<n>"`, use `TaizenTerminalTabs.primaryKey(base)`): mirror agent shell commands into `TaizenTerminals.exec(key, cmd)` so the user sees them live.
3. **AI provider speed:** messages feel slow to start. Add timing logs first (cold start of runtime, `ProviderApiClient` 12 s connect / 20 s read timeouts, no streaming), then keep the runtime warm, stream responses, show "sent" immediately.
4. **GitHub full access:** `GitHubClient.kt` has device-flow login. Widen scopes (repo, workflow, read:org), store the token in `ApiKeyVault`, expose it to git (`GIT_ASKPASS`/credential helper), agents (`GH_TOKEN`) and MCP.
5. **Cloud build for user projects (NDK/C/Flutter/Android):** generate a GitHub Actions workflow into the user's project, push, poll the run through the GitHub API, download the APK artifact, install via `AndroidAppInstaller.kt`.
6. **Shizuku + root:** add Shizuku API (ADB-level commands on the device) and `su` detection; expose as a tool for agents.
7. **UI polish:** apply `MotionKit` to the other screens (lists → `StaggeredEnter`, buttons → `pressScale`, progress → `GlowProgressBar`), split the huge `PocketDevApp.kt` / `MainViewModel.kt` into smaller files, add screen transitions.
8. **VS Code-like preview + Flutter:** file tree + tabs + preview panel; Flutter web preview in a WebView (Flutter SDK installed once into the prefix).
9. **DSH / Antigravity on Termux:** via `glibc-runner` like Claude Code.
10. **Cleanup:** remove dead PRoot paths once everything runs natively; replace remaining upstream docs; add own signing config for release builds.

## Working agreement for AI assistants
- Make **small, reviewable commits**; one TODO item per change. Update `CHANGES-MH-RE.md`.
- Prefer editing existing helpers (`WorkspacePaths`, `TaizenPrefix`, `TaizenRuntime`) over adding parallel path logic.
- State clearly what is **untested**. Never claim a build passes unless CI showed it.
- Keep user-facing strings in `res/values*/strings.xml` where the surrounding code already does; don't break the 6 existing languages.
- Don't touch `LICENSE`, don't re-introduce upstream URLs.

## Ready prompts the owner can paste (Hinglish)
- "AGENTS.md padho. `build-apk` ka failed log ye hai: <log>. Sirf wahi error fix karo."
- "TODO #2 karo: agent ke commands terminal mein live dikhne chahiye."
- "TODO #4 karo: GitHub login ko full access do aur token git aur agents ko do."
- "TODO #7 karo: sab screens mein MotionKit lagao aur UI smooth banao."
- "TODO #5 karo: cloud build wala feature banao jo APK GitHub Actions se laaye."
