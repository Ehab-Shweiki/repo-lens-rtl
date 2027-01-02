[↑ Roadmap](README.md) · [Root](../../README.md)

# Phase 6: a native Windows app

> Status: ⬜ planned on 2027-01-02 at the owner's request ("get ready for a Rust or a C# version, whichever
> suits the language, the display and speed best"). The way it would be built is
> [ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md), **proposed**: Rust with Tauri 2 over
> WebView2, the same viewer (`web/`), the screens in TypeScript. Nothing is built before the owner's go-ahead.
>
> Until the exit criteria are met, the Compose app of [phase 5](phase-5-desktop.md) stays the Windows app of
> the releases.

Legend: ✅ done · 🔄 in progress · ⬜ planned

Where it lives: `desktop-native/` in this repository (the Rust side in `src-tauri/`, the screens in `ui/`), built
and checked on Windows in the `desktop` job of CI beside the Compose app.

| Step | What | Status |
| --- | --- | --- |
| <a id="p61"></a>**P6.1** | **The walking skeleton, and the measurement that decides.** A Tauri 2 window in Arabic and English that opens a folder holding a git repository and draws its README in the existing viewer, right to left. The design values shared with Android (`design/tokens.json`: colours, type, corners, spacing), Android's theme generated from them, and the first screens in their look, with screenshots in light and dark, Arabic and English, beside Android's. The MSI is built, installed, started as a user starts it and uninstalled in CI, with a probe like today's smoke (direction, width). Measured against the Compose app: installer size, time to the first drawn file, memory; and the hosts WebView2 calls. **Gate:** if it is not clearly better, the plan is revisited with the owner | ⬜ |
| <a id="p62"></a>**P6.2** | **Git and the same data.** Clone and update public repositories, the tree, a file at any commit, a file's history across renames, the two texts of a comparison (the viewer compares them as now). `gix` or `git2`, chosen by running `core`'s JGit cases on both. `state.json` and the repositories of `%LOCALAPPDATA%\RepoLensRTL` read as the Compose app wrote them, through shared JSON fixtures | ⬜ |
| <a id="p63"></a>**P6.3** | **The screens for reading and comparing.** Repositories (folders, order, grouped by account), tabs with back and forward, the tree, the path bar, search (names, text, in the file), the display settings, the language, the history and comparisons (*Compare with…*, two commits, two files), export to HTML | ⬜ |
| <a id="p64"></a>**P6.4** | **Local files and opened files.** Local files and their versions, a file opened from outside (the `.md` association, one instance), sending local files to GitHub (pull request, commit, fork, gist) | ⬜ |
| <a id="p65"></a>**P6.5** | **Notes and comments.** Quick notes following their text across versions and their history, notes through GitHub (the same encrypted gists as Android), comments and their queue, GitHub's comments in place | ⬜ |
| <a id="p66"></a>**P6.6** | **Accounts and sites.** Sign in with GitHub (the short code), tokens for GitLab, Gitea, Codeberg, Bitbucket; the tokens of the Compose app read through DPAPI; issues and pull requests | ⬜ |
| <a id="p67"></a>**P6.7** | **Background, tray and the switch.** Updates in the background with notices, the tray, keys and mouse; then the MSI with the Compose app's upgrade code replaces it in place, checked in CI (the old MSI installed, data written, the new one installed, the data read) | ⬜ |

## Exit criteria

- On Windows, the native app does everything the Compose app does ([phase 5](phase-5-desktop.md)), checked by
  the same kinds of runs in CI.
- Its installer is clearly smaller and it starts clearly faster than the Compose app (P6.1's numbers).
- Its screens look like the Android app's: the same colours, type and shapes from the shared design values,
  checked by screenshots in CI.
- Installed over the Compose app, it keeps the repositories, notes, comments, local files and accounts.
- The owner has run it on their own Windows machine.

## Plan changes

| Date | Change | Why |
| --- | --- | --- |
| 2027-01-02 | What is written in Rust and what stays Kotlin made explicit; the look of the Android app added to P6.1 and to the exit criteria, through design values shared by both apps | the owner asked whether the app would be all Rust or use the Kotlin core, and whether its screens would look better than the Compose app's, which looked faded and unlike the Android app |
| 2027-01-02 | Phase 6 planned, with [ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md) proposed: Rust with Tauri 2 rather than C# | the owner asked to get ready for a Rust or C# Windows app, chosen for the language, the display and speed; 0.3.5's Windows app did not start because of its trimmed Java runtime ([P5.11](phase-5-desktop.md#p511)) |

## Log

| Commit | Date | Step | What it delivered |
| --- | --- | --- | --- |
| this commit | 2027-01-02 | measure | the Compose app and the same viewer in Electron measured side by side (disk, start, memory of the process tree) and written in [ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md); WebView2 itself is left to P6.1, on Windows |
| `29aad94` | 2027-01-02 | plan | [ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md) says what is Rust, what is TypeScript and why `core`'s Kotlin is not reused on Windows, and why the Compose app looks faded; P6.1 and the exit criteria take the Android app's look, through design values shared by both apps; no code |
| `ec92e9f` | 2027-01-02 | plan | the plan and [ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md), proposed; no code |
