# Mobile Harness RE

An AI coding workspace for Android with a built-in Termux-style terminal (no PRoot for the shell), workspaces in
`/storage/emulated/0/mobile-harness-re/workspace/<project>`, and GitHub Actions builds.

Repo: https://github.com/pg0979332-web/Mobile-harnees-re

## Build the APK (GitHub Actions, no Android Studio)
1. Settings > Actions > General > **Read and write permissions**; Settings > Pages > Source = **GitHub Actions**.
2. Actions > **taizen-bootstrap** > Run workflow (publishes the patched Termux bootstrap).
3. Actions > **build-apk** > Run workflow. Download `mobile-harness-re.apk` from Releases > `apk-latest`.

See `CHANGES-MH-RE.md` for what changed and what is still in progress.

## For AI assistants
See `AGENTS.md` (architecture, rules, status, TODO).

## Credits and licenses
Based on **Mobile Harness** (MIT, "Mobile Harness Contributors") — see `LICENSE`.
Terminal modules derive from Termux / AndroidIDE and are **GPLv3**; distributing this app means distributing under GPLv3 terms.

## Credits
See `NOTICE.md` (NUViA Musics, Kyant0/backdrop, Haze, Termux, Mobile Harness).
