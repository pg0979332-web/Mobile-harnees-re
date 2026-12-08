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

# Full Android Code Studio UI rebuild
- `ui/theme/Theme.kt`: rebuilt Material 3 dark/light color schemes with full tonal surface container hierarchy (`surfaceContainerLowest`..`surfaceContainerHighest`), `StudioShapes`, and Android Code Studio BlueWave accents (`#99B9FF` / `#335CA8` primary, `#64D9A2` tertiary, `#12141A` dark canvas).
- `ui/components/StudioWidgets.kt`: added reusable `StudioTopBar`, `StudioCard`, `StudioActionRow`, `StudioSectionHeader`, and `StudioStatusBadge` IDE widgets.
- `ui/glass/`: rebuilt `GlassBottomBar` as a docked Material 3 IDE navigation bar with hairline divider and pill indicator, calmed `AmbientBackdrop`, and aligned `GlassSettingsCard` with `surfaceContainerLow`.
- `ui/PocketDevApp.kt`, `AgentScreen.kt`, `SettingsScreenModern.kt`, `SkillsScreen.kt`, `McpServersScreen.kt`, `TaizenTerminalScreen.kt`, `TerminalScreen.kt`, `MarkdownText.kt`: replaced leftover `PocketOrange` accents with `MaterialTheme.colorScheme.primary` (keeping amber only for semantic warnings), upgraded all top bars to `StudioTopBar`, unified cards/composers/editor surfaces.
- Added live 4-preset Studio Palette switcher (`Blue Wave`, `VS Code`, `Sunny Glow`, `Emerald`) in `UiPrefs`, `Theme.kt`, and `SettingsScreenModern.kt`.
- Added Home theme quick-toggle, 3-tile workspace overview strip (`Projects`, `Android`, `Agent`), live project search + type filter chips, language/type badges on `ProjectCard`, chat starter prompt chips in `ChatTab`, and syntax-colored file icons in `FilesTab`.
- Upgraded IDE visuals further: added `Catppuccin` & `Tokyo Night` presets (6 total live Studio Palettes with tri-color swatches + quick theme cycler card in Settings), subtle IDE dot-matrix backdrop + glowing bottom nav bar accent pill, gradient Hero Banner + 2-column Bento quick-action tiles + staggered animated `ProjectCard` with colored left accent bar, AI Cockpit welcome card + asymmetric message bubbles in `ChatTab`, and pulsing live status dot in `AgentScreen`.
- `ui/components/ClaudeActivityUi.kt` & `ui/PocketDevApp.kt`: added Claude-style animated starburst (`ClaudeStarburst`), live thinking & running-command shimmer disclosure (`ClaudeTimelineDisclosure`), connected vertical tool timeline with `[>_]` icons, `"Summary"` timeline bottom sheet, and Command Detail + `"Response"` inspector sheet; rebuilt `ChatTab` composer with `+` Media/Camera/Files/Skills popup menu, Agent pill, and media thumbnail chips.

# Android IDE Branding, Claude AI Theme, Real Tool Sizes, Command Output & Update Safety
- Branding & Icons: renamed `app_name` to `Android IDE` across all 7 locales (`values*/strings.xml`), replaced launcher icon drawables (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher.xml`, `ic_notification.xml`), updated in-app `BrandMark` to a custom Compose `Canvas` `</>` squircle emblem, and renamed UI titles across `PocketDevApp.kt`, `SettingsScreenModern.kt`, `RecoveryScreen.kt`, `CrashGuard.kt`, and `MainViewModel.kt`.
- Claude AI Theme & Typography: added `StudioPreset.CLAUDE` (`ClaudeDark` `#141413` warm obsidian + `#D97757` terracotta accent + `#F4F1EA` warm ivory text, and `ClaudeLight` `#FAF9F5`) as the default preset in `UiPrefs.kt` / `Theme.kt`; added explicit `FontFamily.SansSerif` `StudioTypography` passed into `MaterialTheme`; styled `MessageBubble` cleanly like Claude mobile.
- Command Response Capture & Syntax Inspector: prevented premature `ToolCompleted` in `ClaudeRuntimeBridge.WatchPermissionRequests`, parsed JSONArray/JSONObject `tool_result` content blocks cleanly, combined command + `\nResponse:\n<stdout>` in `MainViewModel.kt` (`RuntimeEvent.ToolCompleted`), and added syntax-colored shell & JSON/diff highlighting + live running state in `ClaudeActivityUi.kt` (`CommandDetailView`).
- Real Tool Download Sizes (MB / GB): exposed exact bundle byte sizes and `RuntimeInstaller.formatByteSize` (`B` / `KB` / `MB` / `GB`), forwarded real `TaizenBootstrap` download bytes/progress in `ensureTaizenCore`, added localized `ws_download_total_size` across all 7 `strings_workspace.xml` files, and updated `PocketDevApp.kt`, `SettingsScreenModern.kt`, and `MainViewModel.kt` to display real MB/GB values.
- APK Update Data & Setup Preservation: guarded `.bashrc` in `TaizenBootstrap.writeShellRc` if already present, auto-migrated `taizenCoreMarker` in `RuntimeInstaller.migrateLegacyToolMarkers()` when `bin/node` & `bin/git` exist, ensured `TaizenRuntime.ensureLayout` + `writeTaizenSupportFiles()` run during `RuntimeInstaller.initializeExisting()`, and auto-preserved setup/onboarding flags in `MainViewModel.bootstrap()` when runtime or saved projects/keys already exist.
- Live Preview Browser & Motion: rebuilt `PreviewTab` in `PocketDevApp.kt` with Back/Forward/Reload controls, pill URL bar with live dot, Clear & Copy URL buttons, animated Mobile (`390.dp`) vs Full-Width viewport toggle, and `StudioGradientHero` quick-port chips (`:3000`, `:5173`, `:8080`, `:4200`); updated `MotionKit.kt` (`StaggeredEnter`, `ShimmerBox`) to honor `UiPrefs.reduceAnimation`.
- Shizuku & Root Access (`dev.rikka.shizuku:api` + `provider:13.1.5`): added `DeviceAccessManager.kt`, `MainViewModel` permission listener & probe actions, `SettingsScreenModern` `Shizuku & Root Access` card (with live `PulseDot`, permission grant/launch, live `id` probe output, and `Allow Agents & Terminal` toggle), and `RuntimeInstaller` env exposure (`MH_PRIVILEGED_TOOLS`, `MH_SU_BIN`, `MH_SHIZUKU_READY`).
- Motion & Launcher Polish: aligned `ic_launcher*.xml` to the terracotta/obsidian/mint `Android IDE` `</>` emblem, updated `GlassBottomBar` with spring icon scaling, updated `MotionKit.pressScale` to honor `reduceAnimation`, and added animated borders/transitions on `SettingsAccordion`.

# Phase 6: DeepSeek + Antigravity install natively (was: "not available in the Termux runtime yet")
- `RuntimeInstaller.installTaizenDsh`: `npm install @deepseek-ai/dsh@DSH_VERSION` into `$PREFIX/lib/dsh`, Android hard-link patch, launcher symlink
  `$PREFIX/bin/dsh`, shebang rewritten to `$PREFIX/bin/node` (no /usr/bin/env), verify `dsh --profile headless --help`.
- `installTaizenAgyBinary`: official linux-arm64 binary stored as `$PREFIX/lib/taizen/agy-native` + `grun` wrapper at `~/.local/bin/agy`.
- `writeTaizenGrunWrapper` is shared by Claude Code and Antigravity.
- If an install still fails, the error text now comes from the real failing step (apt / npm / grun). Send it for the next fix.

# Phase 7: Shizuku binder provider
- Manifest: added `rikka.shizuku.ShizukuProvider` (authority `${applicationId}.shizuku`). Without it the Shizuku manager could not
  deliver its binder: the app never showed up in Shizuku's authorized list and `Shizuku.pingBinder()` was always false.
- Where to find it: Settings -> "Shizuku & Root Access" (status, Grant Shizuku, Open Shizuku, Probe).

# Phase 8: Terminal banner removed + `taizen-style` picker
- Default is now a plain minimal prompt (no ASCII logo). Run `taizen-style` in the terminal to preview 6 styles
  (minimal, classic, arrow, twoline, small-logo, big-logo) and `taizen-style <number|name>` to choose; the choice is saved in `~/.taizen_style`.
- `~/.bashrc` is managed by the app (`TaizenBootstrap.refreshShellRc`, runs when a terminal session is created) and is only overwritten when it still
  starts with `# Taizen terminal`. Put personal tweaks in `~/.bashrc.local`.

# Phase 9: Claude Terminal Style UI, Mobile Harness Rename & Instant Background Notifications
- Merged `mobile-harness-re-terminal-style.zip` (DSH & Antigravity native Termux support, `ShizukuProvider` in manifest, `taizen-style` prompt picker + managed `~/.bashrc` sync).
- App Name -> **Mobile Harness**: restored `app_name` to `Mobile Harness` across all 7 `values*/strings.xml` locales and updated UI/report/notification strings (`PocketDevApp.kt`, `SettingsScreenModern.kt`, `RecoveryScreen.kt`, `CrashGuard.kt`, `DeviceAccessManager.kt`, `MainViewModel.kt`, `UiPrefs.kt`, `Theme.kt`).
- Claude Terminal UI Style: added `StudioPreset.TERMINAL` (`#181818` VS Code carbon canvas + `#D97757` terracotta mascot accent + `#4EC9B0` mint plan/mode accent) as default preset; added `ClaudePixelMascot` pixel-art Canvas sprite in `ClaudeActivityUi.kt`; rebuilt `ProjectWorkspace` tab strip into a VS Code-style `CHAT | FILES | TERMINAL | PREVIEW` panel bar and styled `ChatTab` hero + composer with hairline dividers, `>` prompt chevron, pixel mascot header, and monospace status bar; updated `TaizenTerminalScreen.kt` colors to match.
- Fast Background Notifications on Back: added `BackHandler` in `RootScreenHost` (`moveTaskToBack(true)`) so pressing Back never kills `MainActivity`/`MainViewModel`; upgraded `RuntimeExecutionService` result channel `task-results-v2` to `IMPORTANCE_HIGH` + `PRIORITY_HIGH` + `DEFAULT_ALL`; added direct `notifyTaskResultNow(...)` across `ClaudeRuntimeBridge`, `DshRuntimeBridge`, `AntigravityRuntimeBridge`, and background terminal finishes; added `MainActivity.isForeground` tracking and `POST_NOTIFICATIONS` runtime check.

# Phase 10: Fix Antigravity Login/Token, DeepSeek Termux Install & Top Bar Cleanup
- Antigravity Auth (`AntigravityAuthController.kt`, `RuntimeInstaller.kt`, `TaizenRuntime.kt`): fixed `officialCredentialFile()` to point to `TaizenPrefix.homeDir/.gemini/antigravity-cli/antigravity-oauth-token` instead of legacy `runtime/ubuntu/root/...`; auto-extracted `code=` if user pastes full `http://localhost` redirect URL; removed brittle `handshakeReplies > 0` check before OAuth menu selection; ensured `TaizenRuntime.ensureLayout` migrates any stray `taizen-root/root` dirs to symlinks BEFORE writing `agy`; mirrored TLS CA certs to `glibc/etc/ssl/cert.pem` + `etc/ssl/certs/ca-certificates.crt` and ensured `glibc-runner` (`grun`) installs automatically.
- DeepSeek Harness Termux Install (`RuntimeInstaller.kt`): fixed `installTaizenDsh` to call `writeTaizenSupportFiles()`, auto-install `nodejs` if missing, pass explicit `--install-strategy=hoisted --cache $PREFIX/tmp/npm-cache` with `TMPDIR`, recursively locate `@deepseek-ai/dsh-session-persistence-jsonl` & `dsh-fs-local` in `applyDshAndroidCompatibility()`, and write a direct Kotlin sh+node launcher at `$PREFIX/bin/dsh` (replacing fragile `sed -i` shebang rewriting).
- Clean Minimal Top Bar (`PocketDevApp.kt`): removed the extra top panel tab strip from `ProjectWorkspace` (restoring `GlassBottomBar` cleanly at the bottom), removed extra top subtitle/command lines in `ProjectsScreen` and `ChatTab`.
