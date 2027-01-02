[↑ Root](../README.md) · [Phase 6](../docs/roadmap/phase-6-native-windows.md) · [ADR-0018](../docs/adr/0018-a-native-windows-app-in-rust-with-tauri.md)

# RepoLens RTL for Windows (Tauri 2)

The native Windows app of phase 6: Tauri 2 over WebView2, the same viewer as Android (`web/`), the screens in
TypeScript (`ui/`) and the work behind them in Rust (`src-tauri/`). It is built beside the Compose app, which is
called **RepoLens RTL Classic** from P6.1 and stays the full Windows app until phase 6 reaches its exit criteria.

What P6.1 does: a window in Arabic or English, light or dark, with the colours of `design/tokens.json`, that
opens a folder and draws its README in the viewer, right to left. A folder holding a git repository is read
from its last commit (`gix`); a plain folder from the disk. Images in the README come from the same folder
through the `repo:` protocol (`http://repo.localhost/<id>/<rev>/<path>` in WebView2). Nothing is written in the
folder, and nothing in the Classic app's data folder (`%LOCALAPPDATA%\RepoLensRTL`).

## Layout

| Path | What |
| --- | --- |
| `ui/index.html`, `ui/app.css`, `ui/main.ts` | the bar (open folder, colours, light or dark, the language) over the viewer in a frame of the same origin; the viewer gets the request Android sends (`window.viewer.open`) and posts to `window.Bridge.postMessage`, a function of this page |
| `tools/build-ui.mjs` | `dist/`: the page, `main.ts` bundled, `tokens.css` from `design/tokens.json`, and the viewer built by `web/build.mjs` (`app/src/main/assets/web`) in `dist/viewer` |
| `src-tauri/src/lib.rs` | the window, the commands (`open_folder`, `smoke_args`, `elapsed_ms`, `smoke_done`), the `repo:` protocol, the smoke mode |
| `src-tauri/src/repo.rs` | a folder read: README at `HEAD` or from the disk, a file at a commit, safe relative paths |
| `src-tauri/icons/` | the Android launcher icon (`icon.svg`) and the files made from it by `npx tauri icon src-tauri/icons/icon.svg` |

## Build and run

```sh
(cd ../web && npm ci && npm run build)   # the viewer
npm ci
npm run typecheck
(cd src-tauri && cargo test)             # on Linux it needs libwebkit2gtk-4.1-dev
npx tauri build --bundles nsis           # on Windows: the per-user installer in src-tauri/target/release/bundle/nsis
npx tauri build --no-bundle              # elsewhere: the program alone
```

The smoke mode, used by CI (`tools/native-smoke.ps1`): `repo-lens-rtl --smoke <folder> <out.json> [--hold <ms>]
[--net-log <file>]` opens the folder, waits for the README to be drawn (and its diagrams and images), writes
the probe (direction, width, headings, tables, the time to the drawn README) to `<out.json>`, and closes after
`--hold`. It uses its own WebView2 data folder, `<out.json>.webview`; `--net-log` records WebView2's network.

## The installer

An NSIS installer for the user alone, without an administrator, in `%LOCALAPPDATA%\RepoLens RTL`, named
`repo-lens-rtl-<version>.exe` in CI and in the releases. Tauri's MSI installs for the whole machine and needs an
administrator, while the project's Windows installer has been per-user since P5.6; the MSI that replaces the
Classic app in place (P6.7) needs a WiX template of our own with the Classic's upgrade code.
