[↑ ADRs](README.md) · [Root](../../README.md)

# ADR-0018 - The next Windows app is native: Rust with Tauri 2 over WebView2, the same viewer, the screens in TypeScript

Status: **accepted** (2027-01-02, the owner's go-ahead: "I approve ADR-0018, start with step P6.1"). [P6.1](../roadmap/phase-6-native-windows.md#p61) is being built; from it the Compose app is called **RepoLens RTL Classic** and both Windows installers are attached to each release, side by side.
When accepted, it replaces [ADR-0009](0009-desktop-compose-and-jcef.md) for Windows once phase 6 reaches its
exit criteria; until then the Compose app stays the Windows app and is fixed as before.

The owner asked to get ready for a Rust or a C# version of the Windows app, whichever suits best, above all
for the language (Arabic, right to left), the display and speed.

## Context

- **The display is the web viewer.** What a file looks like (right to left, word diffs, tables, KaTeX, Mermaid,
  Plotly) is the TypeScript viewer in `web/` (about 6,000 lines, 136 tests), drawn by a browser engine: Android's
  WebView, and on Windows a Chromium bundled through JCEF ([ADR-0001](0001-native-shell-webview-viewer.md),
  [ADR-0009](0009-desktop-compose-and-jcef.md)). Any Windows app keeps it, so it needs a web view.
- **The cost of today's app is its weight.** The Compose app runs on a JVM with a trimmed runtime and its own
  Chromium. The 0.3.5 MSI is 299 MB, and the app takes 375 MB once installed; on first start it unpacks
  Chromium again into the data folder. It starts slowly. And the trimmed runtime is a failure class of its own:
  0.3.5 did not start at all because one JDK module was left out ([P5.11](../roadmap/phase-5-desktop.md#p511)).
- **What would be ported.** `core/` (about 8,000 lines of Kotlin, 304 tests: git, accounts and sites, GitHub's
  API, comments, notes and their tracking, local files, uploads) and the desktop screens (about 12,900 lines of
  Compose). Android keeps `core/` in Kotlin either way.
- **Measured on 2027-01-02** (Linux under Xvfb, 4 cores, software rendering for both; the same viewer files
  and the project's README, 49 KB of Arabic with tables). PSS is the memory of the whole process tree with
  shared pages counted once:

  | | The Compose app (0.3.6, packaged) | The same viewer in Electron 45.8.3 |
  | --- | --- | --- |
  | On disk | 377 MB installed, then 360 MB of Chromium unpacked into the data folder on first start | 273 MB, and 14 MB of viewer files |
  | First start | 5.6 s to an empty window (Chromium unpacked) | 0.56 s to the README drawn |
  | Later starts | 1.6 s to an empty window | 0.17 - 0.26 s to the README drawn |
  | Memory | about 700 MB idle (the JVM's process alone 457 MB, Chromium's seven helpers about 240 MB); about 810 MB with the README drawn | about 265 MB with the README drawn (Node's process 89 MB, Chromium's five helpers about 175 MB) |

  So the weight is the JVM's process and the unpacked Chromium, not the browser engine. Tauri on Windows has no
  JVM, no Node and no Chromium of its own; WebView2 runs Chromium's helpers as Electron does, so its memory
  should stay near those helpers. Measured on Windows in P6.1, below. For scale, VS Code's user installer
  (Electron) is 261.9 MB (1.151.1), the 0.3.6 MSI 299.5 MB.
- **Measured on Windows on 2027-01-02** ([P6.1](../testing/reports/2027-01-02-p6.1.md#measured-on-windows), the CI
  run of `10dd548`, GitHub's `windows-latest` runner; each app installed from its installer; memory of the
  process tree):

  | | RepoLens RTL (Tauri, WebView2) | RepoLens RTL Classic (Compose, JCEF) |
  | --- | --- | --- |
  | Installer | **5.1 MB** (`.exe`, NSIS) | 285.7 MB (`.msi`) |
  | Installed | **7.8 MB** | 363.2 MB |
  | Written by the first start (data folder) | **5.2 MB** (WebView2's profile) | 373.1 MB (Chromium unpacked, and the rest) |
  | First start, a new data folder, to the README drawn | **7.0 s** | 16.8 s |
  | A later start, to the README drawn | **1.0 s** | not measured: its window alone took 2.6 s |
  | A later start, to the window | **0.09 s** | 2.6 s |
  | Memory, the README drawn: private / working set, 7 processes each | **128 MB** / 354 MB | 526 MB / 633 MB |
  | Memory, 8 s after a start as a user starts it | **110 MB** / 316 MB | 470 MB / 470 MB |
  | Hosts asked, besides its own | `config.edge.skype.com`, `ecs.nel.measure.office.net` | none but the two reserved names; nothing from Google |

  So the Tauri app is clearly smaller and faster: the gate of P6.1 is met.
- **Windows 10 and 11 ship WebView2** (Microsoft Edge's Chromium, the Evergreen runtime). An installer can bring
  its bootstrapper for a machine that lacks it.
- Versions on 2027-01-02 (crates.io, NuGet): `tauri` 2.13.1 (its bundler makes MSI with WiX, and NSIS), `wry`
  0.58.3, `git2` 0.22.0, `gix` 0.91.0, `reqwest` 0.13.6, `windows` 0.101.0, `keyring` 4.2.0;
  `Microsoft.WindowsAppSDK` 2.7.2, `Microsoft.Web.WebView2` 1.0.4443.33, `LibGit2Sharp` 0.32.0, `Avalonia` 12.2.2.

## Decision

**Rust with Tauri 2.** On Windows Tauri draws in WebView2, so:

1. **The viewer stays as it is**: the same bundle as Android, drawn by the same Chromium engine family as
   today's JCEF. Right to left, Arabic shaping, fonts, KaTeX and Mermaid come out as they do now, without a
   bundled Chromium.
2. **The screens are written in TypeScript and HTML** beside the viewer (the same `web/` tools and Node tests),
   `dir="rtl"` or `dir="ltr"` by the chosen language. One text engine draws the file and the app around it, so
   Arabic looks and wraps the same in a menu, a dialog and the file.
3. **The work behind them is Rust**: git with `gix` or `git2` (chosen in P6.2 by running the JGit cases of
   `core`'s tests on both), HTTP with `reqwest`, the JSON files with `serde`. The app reads **the same data
   folder** (`%LOCALAPPDATA%\RepoLensRTL`: `state.json`, notes, comments, local files) and the tokens through
   **DPAPI with the same entropy** as `DesktopVault`, so moving from the Compose app keeps everything.
4. **The installer keeps the upgrade code** of today's MSI, so it replaces the Compose app in place
   ([ADR-0014](0014-update-in-place.md)).

**What is written in what.** The Windows app has no Kotlin and no JVM:

| Part | Language | From where |
| --- | --- | --- |
| The viewer (the file, comparisons, notes and comments in place) | TypeScript | `web/` as it is, the same bundle as Android |
| The screens (repositories, tree, tabs, history, settings, dialogs) | TypeScript, HTML and CSS | new, in `desktop-native/ui/`, beside the viewer |
| The work behind them (git, the sites' APIs, files, tokens, notices, the tray) | Rust | new, in `desktop-native/src-tauri/`: `core`'s Kotlin ported |

`core` cannot be called from Rust as it is. It stands on the JVM: JGit, Java's HTTP (`HttpURLConnection`) and `javax.crypto`
have no Kotlin/Native form, so it cannot be compiled to a Windows library. And running it beside the app in
a JVM would bring back the runtime this decision removes. So `core` is ported to Rust, and Android keeps the
Kotlin one. The two stay equal through shared cases (see Consequences).

**The look: the Android app's.** The Compose app looks faded and unlike the phone for reasons in its code,
not in Compose. Its theme is Material's default (`lightColorScheme()` and `darkColorScheme()`, a lilac
baseline), where Android uses the app's blue palette, or the wallpaper's colours from Android 12. Its
typography keeps the layout's direction for every text, where Android takes each text's direction from its
first strong letter. And its menus are drawn by Skia with another font than the document's Chromium. The
native app keeps one design for both apps:

- **The same design values**: colours (light and dark, and the added, removed and changed colours), type
  sizes, corners and spacing, written once in `design/tokens.json`. Android's theme and the native app's CSS
  variables are generated from that file, so a change reaches both.
- **The same screens' shape**: the top bar, lists, cards, menus, dialogs and the message bar follow
  Material 3 as on Android, laid out for a mouse and a wide window. On Windows the system's accent colour can
  stand where Android uses the wallpaper's colours.
- **One text engine**: menus, dialogs and the document are drawn by the same WebView2 with the same font.
  Arabic shapes and wraps alike everywhere, and each text takes its own direction (`dir="auto"`).
- **Checked, not assumed**: P6.1 takes screenshots of the screens in light and dark, in Arabic and English,
  in CI, beside the Android app's screens for the same state.

**Why not C#.** WinUI 3 (or WPF) with the WebView2 control would show the same viewer as fast. But the screens
would be XAML: a second UI toolkit with its own right-to-left rules (`FlowDirection`) and text stack beside the
viewer's, kept in step by hand. It is Windows only, and its core could never serve the Android app. C#'s
strengths are real (mature Windows tooling, native controls, `LibGit2Sharp`), but the app's weight is its
display, and that is web either way.

## Consequences

- **Smaller and faster, measured in P6.1.** No JVM and no bundled Chromium: an installer of 5.1 MB instead
  of 285.7 MB, a later start that draws the README in 1.0 s where the Compose app shows its window in 2.6 s,
  and a quarter of its private memory with the README drawn (128 MB against 526 MB). Had it not been clearly
  better, the plan would have been revisited before P6.2.
- **Two cores for a while.** Android keeps the Kotlin `core`; Windows gets a Rust one. Their behaviour is kept
  equal by shared cases: JSON fixtures and expected results written once and run by both test suites. Later the
  Rust core could serve Android too, through UniFFI; that is not decided here.
- **WebView2 is Microsoft's.** It may call Microsoft's services (SmartScreen, updates) as JCEF called Google's.
  P6.1 records WebView2's network like the `desktop` job records Chromium's, and turns off what can be turned
  off. On Windows it asked `config.edge.skype.com` and `ecs.nel.measure.office.net`. A machine without WebView2 gets it from the installer's bootstrapper.
- **The Compose app stays until phase 6 is done**: it is still the Windows app in the releases, and fixes go to
  it. Both are built in CI meanwhile.
- The port is large (about 21,000 lines of Kotlin behind two apps' worth of screens). It is split into steps that
  each ship something that runs on Windows in CI ([phase 6](../roadmap/phase-6-native-windows.md)).
