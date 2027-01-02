[↑ docs](../README.md) · [Root](../../README.md)

# Roadmap

> **Where we are now** (current step, what waits): [progress](../progress.md).

The work is split into **phases** and **steps** (`P<phase>.<step>`, one commit each).
Every phase file has the step details, the exit criteria and a **log** of what each
commit delivered.

## Phases

Legend: ✅ done · 🔄 in progress · ⬜ planned

| Phase | Goal | Status | Version | File |
| --- | --- | --- | --- | --- |
| **0** | Foundation: repository, shared viewer core with tests, app skeleton, APK from CI | ✅ | 0.1.0 | [phases-0-2-reader](phases-0-2-reader.md) |
| **1** | Reader: clone and update, file tree, Markdown with RTL, links and back, tabs | ✅ | 0.1.0 | same |
| **2** | Compare: file history, rendered diff with any commit, "since last read", code view and code diff | ✅ | 0.1.0 | same |
| **3** | Review: GitHub account, private repositories, comments sent to GitHub, existing comments, offline queue | ✅ | 0.2.0, 0.2.1 | [phase-3-review](phase-3-review.md) |
| **4** | Polish: sorting, search, copying a path, background updates with notifications, KaTeX and Mermaid, side-by-side diff on tablets; comparing two files (P4.18); forward, the files tree beside a file, a page exported (P4.19); the tree in every folder, the export's layout and the repository's details (P4.20); quick notes on highlighted phrases, followed across versions (P4.21); a changed table row shown old then new (P4.22); one quick note on several phrases (P4.23); a nested list compared item by item and a code fence line by line (P4.24); moving to each detailed change, with its dots beside the scrollbar (P4.25); the repository's issues and pull requests in the app (P4.26); Back returns to where the page and the list were (P4.27); GitHub at the open folder, file or comparison (P4.28); two inline layouts, in the line and under it (P4.29); every Mermaid diagram, the full build loaded when needed (P4.30); charts in Markdown, Plotly loaded when needed (P4.31); display settings in their tab and Settings from every screen (P4.32); the repository's own site, GitLab and others (P4.33); the file's menu with icons and groups (P4.34); movable viewer buttons and going to a note (P4.35); opening a saved export from its message (P4.36); comparison colours, the menu's icons on the left and fewer display settings (P4.37); two versions of one file and the comparison's header (P4.38); a file's history compared with the current version (P4.39); the details of a title in the owner's order and *History* in the top bar (P4.40); every name RepoLens (P4.41); the details of two files compared (P4.42); accounts on GitLab, Bitbucket, Codeberg and Gitea, several at once (P4.43); the update keeps the app and its data (P4.44); what changed only where it does not show is not marked (P4.45); repositories by account, and their link shared (P4.46); a repository renamed on its site is followed (P4.47); a choice of English or Arabic (P4.48); the history of a note (P4.49); versions of local files (P4.50); a file opened from outside the app (P4.51); notes through GitHub (P4.52); a note's commits by their number, a cut text shown whole (P4.53); the phone's top bar clear of Back (P4.54); local files sent to the repository on GitHub (P4.55) | 🔄 | 0.3.0; P4.18 - P4.23 in 0.3.1; P4.24 - P4.36 in 0.3.2; P4.37 - P4.40 in 0.3.3; P4.41 - P4.48 in 0.3.4; P4.49 - P4.55 in 0.3.5; P4.56 in 0.3.6 | [phase-4-polish](phase-4-polish.md) |
| **5** | Windows desktop: the app on a desktop, over the same `core` and viewer ([ADR-0007](../adr/0007-windows-desktop-is-a-target.md), [ADR-0009](../adr/0009-desktop-compose-and-jcef.md)); the walking skeleton (P5.1); history, comparisons, *since last read* and an update on the desktop (P5.2, first part); tabs, a search of names and text, find in the file and settings on the desktop (P5.2, second part); the files tree, local files and a page exported on the desktop (P5.2, third part); quick notes on the desktop (P5.2, fourth part, which completes it); a GitHub account, private repositories, issues and pull requests on the desktop (P5.3, first part); comments read, written and sent on the desktop (P5.3, second part, which completes it); updates in the background with a Windows notification (P5.4); a shortcut for every action, right-click menus and panes resized by dragging (P5.5); an MSI with a trimmed Java runtime attached to the release, and an embedded Chromium that asks Google nothing at start (P5.6); then what the phone still has alone: history and commits (P5.7, built), repositories (P5.8, built), the open file's tools (P5.9, built), before the owner's run on Windows; fixes after the owner's first look (P5.10, built); the app starts again after 0.3.5 (P5.11, built) | 🔄 | 0.3.2 (the first MSI), 0.3.3 (P5.7 - P5.9), 0.3.4 (P5.10), 0.3.6 (P5.11, P5.12) | [phase-5-desktop](phase-5-desktop.md) |
| **6** | A native Windows app ([ADR-0018](../adr/0018-a-native-windows-app-in-rust-with-tauri.md), proposed): Rust with Tauri 2 over WebView2 and the same viewer, lighter and faster than the Compose app, installed over it with the same data; a walking skeleton measured against the Compose app decides whether it goes on (P6.1) | ⬜ | - | [phase-6-native-windows](phase-6-native-windows.md) |

```mermaid
flowchart LR
  P0["0 Foundation"] --> P1["1 Reader"] --> P2["2 Compare"] --> P3["3 Review<br/>GitHub comments"] --> P4["4 Polish"] --> P5["5 Windows desktop"] --> P6["6 Native Windows"]
```

## How the plan changes

- A step is added, split or dropped in its phase file, with a line in the file's
  *Plan changes* section saying why. Step ids are never reused.
- A decision that shapes more than one step gets an [ADR](../adr/README.md).
- Publishing on Google Play is not a phase: the build already produces a signed bundle
  when a release key is configured ([README](../../README.md#التوقيع-والنشر-على-google-play));
  the owner decides when.
