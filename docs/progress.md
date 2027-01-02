[↑ docs](README.md) · [Root](../README.md)

# Progress

> Where the project is today. Updated by every commit that changes the current step,
> what works, or what waits. The story of each commit is in the
> [Arabic log](progress-log.ar.md); the numbers are in the
> [test reports](testing/reports/README.md).

<a id="where-we-are"></a>
## Where we are

| | |
| --- | --- |
| Version | 0.1.0 (reader and compare); **0.3.6** is P4.56 (a pull request from a fork, files to a gist), the Windows app starting again (P5.11) and what the phone had alone on it (P5.12) ([notes](releases/0.3.6.md)), published by the [release workflow](releases/README.md) from its release commit `8e8c747` (2027-01-02, tag `v0.3.6` with its APKs and MSI) at the owner's request; **0.3.5** is P4.49 - P4.55 (the history of a note, versions of local files, a file opened from outside, notes through GitHub, a note's commits by number, the phone's bar clear of Back, local files sent to GitHub) ([notes](releases/0.3.5.md)), published by the [release workflow](releases/README.md) from its release commit `c610ecd` (2026-12-30, tag `v0.3.5` with its APKs and MSI) at the owner's request; **0.3.4** is P4.41 - P4.48 (accounts on several sites, the language, repositories by account, a renamed repository followed, the update in place) and the Windows fixes of P5.10 ([notes](releases/0.3.4.md)), published the same way from `8191c36` (2026-12-17, tag `v0.3.4` with its APKs and MSI); **0.3.3** is P4.37 - P4.40, the desktop app completed (P5.7 - P5.9) and the name RepoLens RTL ([notes](releases/0.3.3.md)), published the same way from `8c92aa8` (2026-12-16, tag `v0.3.3` with its APKs and MSI); **0.3.2** is P4.24 - P4.36 and the first Windows installer of the desktop app, P5.2 - P5.6 ([notes](releases/0.3.2.md)), published the same way from `54f009f` (2026-12-16, tag `v0.3.2` with its APKs and MSI); **0.3.1** is P4.18 - P4.23 ([notes](releases/0.3.1.md)), published the same way from `671db3f` (2026-12-15); **0.3.0** is phase 4, P4.1 - P4.17 ([notes](releases/0.3.0.md)), published the same way; 0.2.1 is phase 3 up to P3.15 ([notes](releases/0.2.1.md)), published the same way; `0.2.0` was published by the owner (tag `v0.2.0` on `4239d08`, up to P3.10). The owner tagged `v0.1.0` on `cfa77c0` (phase 3 up to P3.4) and `v0.1.1` on `ff41742` (up to P3.6) |
| Done in phase 3 | [P3.1](roadmap/phase-3-review.md#p31) GitHub account with a personal access token; [P3.2](roadmap/phase-3-review.md#p32) write a comment, kept on the device; [P3.3](roadmap/phase-3-review.md#p33) send comments to GitHub; [P3.4](roadmap/phase-3-review.md#p34) show the comments already on GitHub, and reply; [P3.5](roadmap/phase-3-review.md#p35) sign in with GitHub (a GitHub App, device flow); [P3.6](roadmap/phase-3-review.md#p36) choose a repository from the account; [P3.7](roadmap/phase-3-review.md#p37) fixes after the owner's run (card, theme, message bar, update inside a file, comments of every commit); [P3.8](roadmap/phase-3-review.md#p38) commit view (line counts, a commit's whole tree with marks, list or tree of changes, file filter); [P3.9](roadmap/phase-3-review.md#p39) changed tables row by row; [P3.10](roadmap/phase-3-review.md#p310) comments in groups (*Send all* as one review, several elements, a sentence); [P3.11](roadmap/phase-3-review.md#p311) a changed file in a commit's tree opens as a comparison, counts in *History*, the full title on a tap; [P3.12](roadmap/phase-3-review.md#p312) compare any two commits from *History*, a long-press menu, cumulative counts and commit numbers, a side list of changed files; [P3.13](roadmap/phase-3-review.md#p313) issues that link a line of a file and the pull request's conversation are read and can be answered; [P3.14](roadmap/phase-3-review.md#p314) what the app wrote keeps its own look, `@name` only for GitHub's own comments; [P3.15](roadmap/phase-3-review.md#p315) an element added to the same comment can be taken back |
| Current step | **[P6.1](roadmap/phase-6-native-windows.md#p61)** (in progress): the Windows app in Tauri, its skeleton and installer beside *RepoLens RTL Classic*, the Compose app's new name; [ADR-0018](adr/0018-a-native-windows-app-in-rust-with-tauri.md) accepted. Before it, [P4.58](roadmap/phase-4-polish.md#p458): import a folder. 0.3.6 is published |
| Next | The owner's word on going on to [P6.2](roadmap/phase-6-native-windows.md#p62) (git and the same data), P6.1's gate being met on Windows ([numbers](testing/reports/2027-01-02-p6.1.md#measured-on-windows)); what is left of P6.1 (the screenshots in dark and English beside Android's, WebView2's two Microsoft hosts); the owner's single run of the desktop app on Windows ([MT-296 - MT-305](testing/manual.md#the-desktop-app-p51) and the cases of each step), and of the Tauri app ([MT-684 - MT-687](testing/manual.md#the-windows-app-in-tauri-p61)) |
| Branch | `claude/android-docs-review-app-o86ym0`, the default branch (no pull request opened; the owner has not asked for one); `main` follows the releases at the owner's request: created at `671db3f` (0.3.1), moved forward to `54f009f` (0.3.2), then to `8c92aa8` (0.3.3), then to `8191c36` (0.3.4), then to `c610ecd` (0.3.5), then to `8e8c747` (0.3.6); it is not the default branch |
| CI | **green on every commit it ran on from `b300117` to `10dd548` (P6.1)**, the Windows `desktop` job too, which builds the MSI, installs it, runs the installed program and uninstalls it each time. Green did not mean the installed app starts: its smoke left `main` before the line that stopped 0.3.5, so from P5.11 the job also starts it as a user does, and on `3a67277` and `ac4b4fd` its window showed. On `10dd548` the new `desktop-native` job passed on its first run: the Tauri app's installer built, installed without a question, probed on a first and a later start, started as a user starts it and removed; the Classic MSI measured the same way ([numbers](testing/reports/2027-01-02-p6.1.md#measured-on-windows)). On `b300117` (P5.6 fix 4): the MSI was built, installed in `%LOCALAPPDATA%\Docs RTL Reader` without a question, the installed program passed the whole smoke on its own runtime (Arabic dates, the code page, TLS, the four policies), its Chromium asked only `gaia.docsreader.invalid` and `google.docsreader.invalid`, and it was uninstalled ([report](testing/reports/2026-12-15-p5.6.md#windows)); red on `81fb15d` (P5.6 fix 3): the smoke runs passed, the MSI was built and installed in `%LOCALAPPDATA%\Docs RTL Reader`, and the installed program ran and left with 0, but the lines it copies to a file were lost (no console: the copy wrote to the console first); fixed in the next commit ([report](testing/reports/2026-12-15-p5.6.md#windows)); red on `b807b49` (P5.6 diagnosis): the smoke runs passed; the `Installer` step printed WiX's error, ICE64 on the folder `Programs` (a folder in the user's profile that the uninstall does not remove); the next commit installs to one folder ([report](testing/reports/2026-12-15-p5.6.md#windows)); red on `eb76f79` (P5.6 fix 2): the build and both Windows smoke runs passed; the MSI was not built with the folder inside `Programs` (jpackage exit 1; what WiX said was in a file the job did not keep); the next commit prints it ([report](testing/reports/2026-12-15-p5.6.md#windows)); red on `0e03b0e` (P5.6 fix): the build passed; on Windows the network check passed (Chromium asked only `gaia.docsreader.invalid` and `google.docsreader.invalid`), the MSI was built and installed, but to `%LOCALAPPDATA%\ProgramsDocsRtlReader` (a backslash lost on the way to jpackage), so the installed run stopped; fixed in the next commit ([report](testing/reports/2026-12-15-p5.6.md#windows)); red on `63ce154` (P5.6): the build passed; the Windows `desktop` job stopped at its new network check, because Chromium on Windows still asked `www.google.com` and `csp.withgoogle.com` (the policies were in the registry, the runtime had what it needs); fixed in the next commit ([report](testing/reports/2026-12-15-p5.6.md#windows)); green on `d165e56` (P5.5), the Windows `desktop` job too: on Windows a right click on a link in the viewer opened its menu at the pointer, *نسخ الرابط* copied it, and the sidebar's width was kept; the keys the smoke run presses did not reach the app there either (`"zoomIn":false`), so the shortcuts with the focus in the viewer are left to the owner's run; green on `fdd04d1` (P5.4), the Windows `desktop` job too: on Windows the background check told two changed files once and opened their list, and the notification area showed an icon and a notification (`"supported":true,"shown":true`); green on `c50d4a5` (P5.3, second part), the Windows `desktop` job too: on Windows a comment was chosen by a click, saved on the branch, drawn as a badge and listed by a click on it; green on `54b5bbe` (P5.3, first part), the Windows `desktop` job too: on Windows the token was kept with DPAPI (`"windows":true,"plain":false`) and an issue page drawn right to left; green on `d03f85b` (P4.26), the Windows `desktop` job too; green on `32f1d8c` (documents) and `cf72ef1` (P4.25), the Windows `desktop` job too, which moved to a change and read its dots; green on `9408db4` (P4.24), the Windows `desktop` job too; green on `2cb615b` (P5.2, fourth part), the Windows `desktop` job too: on Windows, in both drawing modes, a note was written on a highlighted word and drawn on it (state `same`, 1 mark, 1 badge); green on `0fcac21` (P5.2, third part), the Windows `desktop` job too: on Windows, in both drawing modes, the page was exported (67,765 bytes) and the local copy was drawn and shown in the tree (274 files); green on `1eac68a` (P5.2, second part), the Windows `desktop` job too: on Windows, in both drawing modes, the text search found 16 lines in 14 files and the find bar found the word at line 3; green on `671db3f` (release 0.3.1): the build with the Windows `desktop` job, and the release workflow, which published `v0.3.1` with its APK; green on `8f97932` (P5.2, first part), the Windows `desktop` job too, which drew a comparison from the history with 3 changes in both drawing modes, and every commit before it; the release workflow with *replace* passed as a dry run on `7420eec` (checked and built, nothing published). The Windows `desktop` job passed on its first run: tests, the app on `README.md` in a native window and offscreen, an MSI ([report](testing/reports/2026-12-14-p5.1.md#windows)) |

## What works today

Everything in [phases 0 - 2](roadmap/phases-0-2-reader.md): clone and update public
repositories, browse, read Markdown right to left, follow links, tabs with their own
history, compare any two versions of a file, file and repository history.

From phase 3: **sign in with GitHub** by approving the app on GitHub with a short code
(no token pasted, a token that renews itself, through the owner's GitHub App, registered on
2026-12-08), or sign in with a personal access token (stored encrypted);
**choose a repository from the account** in *Add repository*, beside the link field; clone
and update **private** repositories, clear messages when access is refused; write a
comment on a block or a line (four types), kept on the device with its block marked,
following its lines across updates; **send** it to GitHub as a review comment on the
branch's pull request, a comment on a commit or an issue, from a queue that waits for
the connection; **see the comments others wrote on GitHub** on their lines (review
comments of the branch's pull request, comments on a commit, issues that link a line of a
file, and the pull request's conversation), kept for reading offline,
and **reply** to them through the same queue. The automated tests run against a fake GitHub;
on the real GitHub the owner signed in on the real GitHub with the short code and listed the account's repositories (after P3.10, which led to P3.11), cloned a private repository (P3.7), and sent a comment from the app that was then read back from GitHub (P3.13, P3.14). Phase 3 is closed. The user-facing
list is in the [README](../README.md#الميزات).

After 0.3.0 (P4.18): **compare any two files** of a repository, from the tree, from an open file
or from a link in it, one of them perhaps a local file, and swap their sides. A long press opens
a menu (a new tab is one of its items) instead of opening a new tab.

After 0.3.0 (P4.19): a **forward** button beside Back (and Alt+→); **the files tree beside an
open file**, from the ⋮, beside it on a tablet and over it on a phone; **a file or a comparison
exported as one HTML page** to share or save, which opens in any browser without the app with the
comparison's colours, struck deleted text, formulas, diagrams and images.

After 0.3.0 (P4.20): **the files tree in any folder**, from the ⋮ of the files screen, and *Expand
all* in it; **a comparison exported inline or side by side**, whichever is shown; **the
repository's details left out** of an exported page unless chosen.

After 0.3.0 (P4.21): **quick notes** on phrases highlighted with a finger, one for each phrase, kept
on the device; followed on other versions and in comparisons (as it was, its element changed, or a
small mark where it was deleted), with current, previous or both shown.

After 0.3.0 (P4.22): a **changed table row whose words went into bold** is shown inline as the old
row and the new one under it, each with its own words marked, not as the whole old and new tables;
a paragraph that changed with its formatting marks its words in the old one and in the new one.

After 0.3.0 (P4.23): **one quick note on several phrases**, sharing its text and date, each phrase
marked with its order and all of them brought out by a tap on one.

From phase 5 (P5.1): a **desktop app** (`desktop/`, for Windows first) that clones a
repository from its link, lists its folders and opens a file in **the same viewer**, in an
embedded Chromium, right to left, with formulas, diagrams and the repository's images;
links to the repository's files open inside it, others in the browser.

From phase 5 (P5.2, first part): on the desktop, **back and forward**, **a file's history** in a pane
beside it with *with the previous*, *show* and *with the current*, the bar **changed since you read
it**, **two files compared** and swapped, and an **update** of a public repository (↻ or F5).

From phase 5 (P5.2, second part): on the desktop, **tabs** (Ctrl+T, Ctrl+W, Ctrl+Tab; a click with Ctrl
opens in a new tab; kept after a restart), a **search** of names or of text in the open folder with
regex, whole word and match case, **find in the open file** (Ctrl+F; a text hit opens with its search
running), and **settings** (theme, direction, font size, wrapping of code, tables, the comparison's
layout and detail).

From phase 5 (P5.2, third part): on the desktop, **the files tree** in the sidebar, **local files**
added to the open folder outside git (shown, compared, deleted), and **a page exported** as HTML
through the system's save dialog.

From phase 5 (P5.2, fourth part): on the desktop, **quick notes** on one or several highlighted
phrases, written in a pane beside the viewer, kept in `notes.json`, followed across versions and
drawn with their state, with the filter of what a comparison draws.

From phase 5 (P5.3, first part): on the desktop, **a GitHub account**: the short code copied and
GitHub opened in the browser, or a token, kept encrypted for the Windows account (DPAPI); **the
account's repositories**, private ones included, cloned with one click and updated with it; the
repository's **issues and pull requests** in the sidebar, each opened as a page in a tab, a reply
written beside it, a pull request's files opened as comparisons. Its second part brings **the
comments**: *تعليق* in the viewer's bar, a click on a paragraph or a line, the comment written in a
pane beside the viewer with more elements, a sentence, its type and a proposed text; badges on the
lines and a list in the sidebar; sent alone, as an Issue or all, through a queue; GitHub's comments
read after an update and a sign-in, drawn and replied to.

From phase 5 (P5.4): on the desktop, **updates in the background** every chosen interval while the
app runs, **kept in the notification area** when its window closes, with **a Windows notification** of
what changed since each repository was last opened; its click opens **the last update's files** in the
sidebar, each a comparison with what was before; a repository with news is marked *جديد*.

From phase 5 (P5.5): on the desktop, **a shortcut for every action** (F1 lists them), run the same
with the focus in the viewer; **right-click menus** on links in the viewer, files, folders,
repositories, tabs, commits, changed files and issues; Ctrl+click or a middle click opens a link in a
new tab; **panes resized by dragging**, their widths and the window's size kept.

From phase 5 (P5.6): **an MSI** with a Java runtime trimmed to what the app uses, installed for the
user alone in `%LOCALAPPDATA%\RepoLens RTL` (`Docs RTL Reader` up to 0.3.2), apart from the data, and attached to the release
from the next version; **the embedded Chromium asks Google nothing at start**.

From phase 5 (P5.7): on the desktop, **the log of the repository or of a folder** with each commit's
lines, the cumulative ones up to a chosen reference and the numbers on the branch; **a commit's
files** beside what is opened, as a list, a tree or the whole commit with the changed files marked,
filtered and totalled; **any two commits compared**. P5.8: **a branch or a shallow copy** when a
repository is added and **the branch switched**; **the order and folders** of the repositories;
**where one is stored**; **a clone or an update cancelled**, and **Update all**; the account's
repositories filtered. P5.9: **Compare with…** a version, **one file's direction**, **table widths
kept per file** and the factor chosen, **the path bar**, a missing heading said, two files compared
from the list.

After 0.3.1 (P4.24): in a comparison **a changed list is merged item by item at every depth**, so no
unchanged item or sub-item shows twice; an item whose text cannot be marked in its line shows its old
text right above the new; **a changed code fence is compared line by line**. And (P4.25) **the arrows
stop at each detailed change**, with a counter, and **a strip of dots beside the scrollbar** shows
where the changes are, in their colours. And (P4.26) **the repository's issues and pull requests in
the app**: listed open or closed and searched, each opened as a page with its conversation, a pull
request's changed files opened as comparisons, a reply sent with the account; a public repository is
read without an account. And (P4.27) **Back returns to where the page and the list were**: a folder,
its search, the history, the changes, the issues, the comments and the home screen, and a file with
diagrams after they are drawn. And (P4.28) **Open on GitHub opens what is open**: the folder, the file
at its version and lines, the compared file in a commit's page or GitHub's comparison, a history. And (P4.29) **an inline comparison under the line**: each changed paragraph, item, row
or line of code old, then new right under it. And (P4.30) **every kind of Mermaid diagram**: mind maps,
architecture diagrams, the ELK layout and formulas in a diagram from the full build, loaded only for
the documents that need it. And (P4.31) **charts in Markdown**: a ```` ```plotly ```` block drawn as an
interactive chart, 2D or 3D, by Plotly loaded only for the documents that have one. And (P4.32)
**Settings in tabs**, Display holding every display option and a switch to show removed text by its
colour alone, without the strike-through; Settings from every screen's ⋮ menu, Back returning there.
And (P4.33) **the repository's own site**: GitLab, Bitbucket, Codeberg and the rest opened at the same
place as on GitHub, by a button named after the site; a copied path starts with the repository.
And (P4.34) **the file's ⋮ menu** with icons and groups, and the same names for switching a comparison.
And (P4.35) **the viewer's floating buttons** move by dragging and keep their place, and **a note's *Go to*** scrolls to it.
And (P4.36) a tap on the message after **an HTML export is saved opens the file**.
And (P4.37) **no dark box inside the colour of a change**, the ⋮ icons at the far left in either language, and **fewer display settings**, with list or tree chosen above a commit's changed files.
And (P4.38) **View old version and View new version** for two versions of one file, **the comparison's details** starting with `#n abc → #m def` and the commits between, and **Comparison details** in the menu of *History*.
And (P4.39) in a file's history **a tap compares with the current version**, shaded and the reference, and **another commit compares that file alone**.
And (P4.40) **the details of a title** start with the compared versions (a file's with the repository and the path, then the commit's long and short ids), and **History stays in the top bar** where the direction was.

After 0.3.3 (P4.43): **accounts on GitLab, Bitbucket, Codeberg and Gitea**, and on a GitLab, Gitea or
Forgejo server of one's own, beside GitHub's, **several on one site**; each repository uses the one
account bound to it, a token goes only to its own server and is kept in its own encrypted file;
comments, issues and pull requests use the repository's GitHub account. Both apps
([ADR-0013](adr/0013-accounts-on-several-sites.md)).

After 0.3.4 (P4.49): **the history of a note**: its earlier texts with the version shown when each was
written, where it was first written, and the commits that changed the text it is on, shown as the
latest, the one before the last edit or a chosen number. Both apps.

After 0.3.4 (P4.50): **versions of local files**: a file added again under its name becomes the new
version and the one before it is kept with its time, outside git and without a commit; the versions are
compared with the current or the next one, or opened alone. Both apps.

After 0.3.4 (P4.51): **a file opened from outside the app**: from a file manager, a download or a share
on Android, and by the `.md` association, a drop or *Open a file…* on Windows; shown in the viewer
outside every repository, kept as a version when opened again, and saved to a repository as a local file.

After 0.3.4 (P4.52): **notes through GitHub**: synced between your own devices through one secret gist,
encrypted on the device with a key from a passphrase, without commits; a repository's notes shown to
others by a link that carries their key, read-only with the writer's name. The GitHub App needs the
account permission *Gists: Read and write* for it ([notes-sync.md](notes-sync.md#allowing-gists)).
(P4.53): a note names its commits by their number on the branch too (`abc1234 #12`), and a text cut by
*…* opens whole on a tap. (P4.54): on a narrow phone the top bar's buttons move into ⋮ instead of running
over Back. (P4.55): local files go to the repository on GitHub as a pull request or a commit, in one commit;
the GitHub App needs *Contents: Read and write* for it ([repo-upload.md](repo-upload.md)). (P4.56): without
write access, as a pull request from the account's fork, with GitHub's own pages when it refuses the fork or
the pull request; and to one gist of the account per repository, text files only. The GitHub App has
*Gists* and *Contents: Read and write* since 2027-01-02.

## What was verified, and how

| What | How | Result |
| --- | --- | --- |
| P6.1: the Tauri skeleton, the Classic name | `desktop-native/`: a folder's README drawn right to left in the viewer, Arabic or English, light or dark, the shared palettes; a per-user NSIS installer built, installed, probed, started and removed in CI and measured beside the Classic MSI; the Compose app renamed *RepoLens RTL Classic* with its upgrade code and data kept; Rust 6 tests, desktop 91 (1 new); run here on Linux under Xvfb; on Windows in CI (`10dd548`): installer 5.1 MB against 285.7 MB, the README drawn on a later start in 1.0 s, 128 MB private memory against 526 MB ([report](testing/reports/2027-01-02-p6.1.md#measured-on-windows)) | not run on the owner's machine: [MT-684 - MT-687](testing/manual.md#the-windows-app-in-tauri-p61) |
| P4.58: import a folder | `FolderImport` in `core`: a git folder cloned and fetched from, a folder of files saved as snapshots; Android through SAF, Windows from a button, a drop or a path; 317 core tests (8 new), 90 desktop (2 new) ([report](testing/reports/2027-01-02-p4.58.md)) | built and tested here; not run on a phone or Windows: [MT-680 - MT-683](testing/manual.md#import-a-folder-p458) |
| P4.57: colour themes | six palettes from `design/palettes.json`, the Material 3 roles derived and checked in CI; 309 core tests (1 new), 88 desktop, 136 viewer; the Windows app seen in three palettes under Xvfb ([report](testing/reports/2027-01-02-p4.57.md)) | built and tested here; not run on a phone or Windows: [MT-677 - MT-679](testing/manual.md#colour-themes-p457) |
| P5.13: the clone from the accounts window | the cause found in the code; 88 desktop tests (3 new: a closed window, a cancelled wait, *Cancel* without progress) ([report](testing/reports/2027-01-02-p5.13.md)) | built and tested here; not run with the owner's repository: [MT-674 - MT-676](testing/manual.md#a-clone-from-the-accounts-window-p513) |
| Release 0.3.6 | `tools/release-check.sh 0.3.6 --skip-tag` passes; CI green on every commit from `55e43dd` to `ac4b4fd`, the Windows job too | published from `8e8c747`: the tag, the two APKs, the MSI and `sha256sums.txt`; the released APK's hash matches, signed with 0.3.5's key, versionCode 10 |
| P5.12: what the phone had alone, on the desktop | the two apps' screens read side by side, 13 gaps closed; 308 core tests (4 new) and 85 desktop tests (4 new) on the model behind them ([report](testing/reports/2027-01-02-p5.12.md)) | built and tested here; **on Windows** (`ac4b4fd`): the `desktop` job installed it, ran its smoke and started it as a user does; the screens not clicked: [MT-663 - MT-673](testing/manual.md#the-desktop-app-what-the-phone-had-alone-p512) |
| P5.11: the Windows app starts | the packaged app reproduced the stop (`NoClassDefFoundError: java/net/http/HttpClient`), then started normally with the module; `checkRuntimeModules` fails without it; an error out of `main` writes `startup-error.txt` and exits 0; 81 desktop tests (2 new) ([report](testing/reports/2027-01-02-p5.11.md)) | fixed here; **on Windows** (`3a67277`): the `desktop` job installed the MSI, started it without arguments as a user does, and its window showed about 8 s later; left: the owner's run [MT-660 - MT-662](testing/manual.md#the-windows-app-starts-p511) |
| P4.56: a pull request from a fork, and files to a gist | 304 core tests (12 new), 79 desktop (1 new) ([report](testing/reports/2026-12-30-p4.56.md)) | pass against the fake GitHub. **Not tried on GitHub itself**: [MT-653 - MT-659](testing/manual.md#a-pull-request-from-a-fork-and-files-to-a-gist-p456) |
| P4.55: files to GitHub as a pull request or a commit | 292 core tests (8 new), 78 desktop (1 new) ([report](testing/reports/2026-12-30-p4.55.md)) | pass against the fake GitHub. **Not tried on GitHub itself**: [MT-648 - MT-652](testing/manual.md#adding-files-to-the-repository-on-github-p455) |
| P4.54: the top bar never runs into Back | 284 core tests (3 new) ([report](testing/reports/2026-12-29-p4.54.md)) | pass. **Not tried on a phone**: [MT-644 - MT-647](testing/manual.md#the-phones-top-bar-never-runs-into-back-p454) |
| P4.53: a note's commit numbers, cut text shown whole | 281 core tests (1 new), 77 desktop ([report](testing/reports/2026-12-29-p4.53.md)) | pass. **Not tried in the apps**: [MT-640 - MT-643](testing/manual.md#a-notes-commits-by-their-number-a-cut-text-shown-whole-p453) |
| P4.52: notes through GitHub | 280 core tests (8 new, against the fake GitHub's gists), 77 desktop (1 new) ([report](testing/reports/2026-12-18-p4.52.md)) | pass. **Not tried against GitHub or in the apps**: [MT-634 - MT-639](testing/manual.md#notes-through-github-p452) |
| P4.51: a file opened from outside the app | 272 core tests (4 new), 76 desktop (2 new) ([report](testing/reports/2026-12-18-p4.51.md)) | pass. **Not tried in the apps**: [MT-629 - MT-633](testing/manual.md#a-file-opened-from-outside-the-app-p451) |
| P4.50: versions of local files | 268 core tests (4 new), 74 desktop (1 new) ([report](testing/reports/2026-12-18-p4.50.md)) | pass. **Not tried in the apps**: [MT-626 - MT-628](testing/manual.md#versions-of-local-files-p450) |
| P4.49: the history of a note | 264 core tests (8 new), 73 desktop ([report](testing/reports/2026-12-18-p4.49.md)) | pass. **Not tried in the apps**: [MT-623 - MT-625](testing/manual.md#the-history-of-a-note-p449) |
| P5.10: Windows fixes after the first look | 136 viewer tests (1 new), 256 core, 73 desktop; the smoke draws a menu over the page and hides nothing around it ([report](testing/reports/2026-12-17-p5.10.md)) | pass. **Not tried on Windows by hand**: [MT-616 - MT-622](testing/manual.md#windows-fixes-after-the-first-look-p510) |
| P4.48: a choice of language | builds; texts unchanged in Arabic ([report](testing/reports/2026-12-17-p4.48.md)) | **Not tried in the apps**: [MT-614 - MT-615](testing/manual.md#a-choice-of-language-p448) |
| P4.47: a renamed repository is followed | `RepoRenamesTest` (6) ([report](testing/reports/2026-12-17-p4.47.md)) | pass here. **Not tried in the apps**: [MT-612 - MT-613](testing/manual.md#a-repository-renamed-on-its-site-is-followed-p447) |
| P4.46: repositories by account, and their link shared | `RepoGroupsTest` (4) ([report](testing/reports/2026-12-17-p4.46.md)) | pass here. **Not tried in the apps**: [MT-608 - MT-611](testing/manual.md#repositories-by-account-and-their-link-shared-p446) |
| P4.45: what changed only where it does not show | `unseen.test.ts` (4) ([report](testing/reports/2026-12-17-p4.45.md)) | pass here. **Not tried in the apps**: [MT-606 - MT-607](testing/manual.md#what-changed-only-where-it-does-not-show-p445) |
| P4.44: the update keeps the app and its data | `AccountsTest` (2 new) and `DesktopAccountsTest` (1 new); the release APK's package and certificate ([report](testing/reports/2026-12-17-p4.44.md)) | pass here. **Not tried over 0.3.3**: [MT-603 - MT-605](testing/manual.md#the-update-keeps-the-app-and-its-data-p444) |
| P4.43: accounts on several sites, one per repository | `AccountsTest` (11) with a recording transport in place of the sites, `DesktopAccountsTest` (7), the Android build; `TokenStoreTest` extended, not run ([report](testing/reports/2026-12-17-p4.43.md)) | pass here. **Not tried on the real sites**: [MT-589 - MT-602](testing/manual.md#accounts-on-several-sites-p443) |
| P4.42: the details of two files compared | `FilesCompareInfoTest` (4) and the desktop's rows of two files (1), the Android build ([report](testing/reports/2026-12-17-p4.42.md)) | pass here. **Not tried**: [MT-587 - MT-588](testing/manual.md#the-details-of-two-files-compared-p442) |
| P4.41: every name RepoLens | the viewer, core and desktop tests, the Android builds (debug, release, instrumented) after the move; the release APK's package and key ([report](testing/reports/2026-12-17-p4.41.md)); the Windows job installs and runs the MSI with the new data folder | pass here. **Not tried**: [MT-585 - MT-586](testing/manual.md#every-name-repolens-p441) |
| The name RepoLens RTL | the viewer, core and desktop tests and the Android build after the rename; the MSI's new folder and program are checked by the Windows job, which installs it and runs `RepoLensRTL.exe` | pass here. **Not tried**: an update over 0.3.2 on a phone and on Windows ([MT-583 - MT-584](testing/manual.md#the-name-repolens-rtl)) |
| P4.40: the details of a title, *History* in the top bar | the desktop's details tests updated (the order of a comparison's and a file's details, the commit's short id, no subtitle) ([report](testing/reports/2026-12-16-p4.40.md)); the Android app builds | pass. **Not tried on a phone nor on Windows**: [MT-579 - MT-582](testing/manual.md#the-details-of-a-title-and-the-history-button-p440) |
| P5.9: the desktop's *Compare with…*, direction, table widths, path bar | 1 desktop test (the choices and both ways of comparing, the direction, the widths kept, the missing heading, the factor, the path bar, two files from the list) ([report](testing/reports/2026-12-16-p5.9.md)) | pass, on Windows too in the `desktop` job. **Not tried in the window**: [MT-573 - MT-578](testing/manual.md#the-desktop-app-the-open-file-p59) |
| P5.8: the desktop's branches, order and folders, storage, cancel, *Update all* | 1 desktop test (both branches and the switch, one shallow branch, the storage details, the orders, the folders, *Update all* with one new and one failed) ([report](testing/reports/2026-12-16-p5.8.md)) | pass, on Windows too in the `desktop` job. **Not tried in the window**: [MT-567 - MT-572](testing/manual.md#the-desktop-app-repositories-p58) |
| P5.7: the desktop's log, a commit's files, two commits compared | 1 desktop test (the log with numbers and counts, a reference, a commit's files and back, two commits, the whole commit, the details, a folder's log) ([report](testing/reports/2026-12-16-p5.7.md)) | pass, on Windows too in the `desktop` job. **Not tried in the window**: [MT-562 - MT-566](testing/manual.md#the-desktop-app-history-and-commits-p57) |
| P4.39: a file's history, a tap compares with the current version | 3 core tests (a tap against the current file or the reference, the current row's own change; the file alone between two versions), 1 desktop test (the pane's click, the current kept, *another commit* and its end) ([report](testing/reports/2026-12-16-p4.39.md)) | pass. **Not tried on a phone nor on Windows**: [MT-557 - MT-561](testing/manual.md#a-files-history-a-tap-compares-with-the-current-version-p439) |
| P4.38: two versions of one file, the comparison's header | 3 core tests (the range with numbers and the commits between, each side's line and the newer; neighbours and no branch; each side of a comparison opened alone, the old only when there), 1 desktop test (the bar's two sides, the details' order, the history's description) ([report](testing/reports/2026-12-16-p4.38.md)) | pass. **Not tried on a phone nor on Windows**: [MT-552 - MT-556](testing/manual.md#two-versions-of-one-file-and-the-comparisons-header-p438) |
| P4.37: comparison colours, the menu's icons, fewer display settings | 1 viewer page check (in the dark theme, code holding a changed word has no box of its own, inline code in an added paragraph and an added table's header are not darker than it and keep its green), 1 core test (a comparison is always sent with words marked; an old `state.json` with the removed setting loads) ([report](testing/reports/2026-12-16-p4.37.md)) | pass; the new check fails on the old colours. **Not tried on a phone nor on Windows**: [MT-546 - MT-551](testing/manual.md#comparison-colours-the-menus-icons-fewer-display-settings-p437) |
| P4.36: open a saved export from its message | the desktop's export test extended (the saved page's message has *فتح* and opens on a click; the failure's has no button) ([report](testing/reports/2026-12-16-p4.36.md)) | pass. **Not tried on a phone nor on Windows**: [MT-542 - MT-545](testing/manual.md#open-a-saved-export-p436) |
| P4.35: movable viewer buttons, go to a note | 1 viewer check (the drawn notes reported, a note brought to the middle and marked, one not drawn refused), 1 core test (the buttons' place: default, kept, held at the edge) ([report](testing/reports/2026-12-16-p4.35.md)) | pass. **The drag not tried on a phone, *Go to* not on a phone nor on Windows**: [MT-536 - MT-541](testing/manual.md#movable-viewer-buttons-and-go-to-a-note-p435) |
| P4.34: the file's menu with icons and groups, the same names | 1 desktop test (a comparison and a file switched in place, without a step back) ([report](testing/reports/2026-12-16-p4.34.md)) | pass. **The menu not seen on a phone, the bar not on Windows**: [MT-531 - MT-535](testing/manual.md#the-files-menu-icons-groups-and-the-same-names-p434) |
| P4.33: the repository's own site, a path with its repository | 7 core tests new (the site's name, GitLab, Bitbucket, Gitea and Codeberg, an unknown site, GitHub through the same mapping, the path with its repository), 4 changed (the path bar); GitLab's and Bitbucket's links tried on their public sites ([report](testing/reports/2026-12-16-p4.33.md)) | pass. **Not run on a phone or on Windows**; Codeberg and Gitea not reached from here: [MT-526 - MT-530](testing/manual.md#the-repositorys-own-site-and-a-path-with-its-repository-p433) |
| P4.32: display settings in their tab, the strike-through switch, Settings from every screen | 1 browser check (struck through by default, not with the switch off, the background kept, carried into the export), 1 core test new (the same display settings sent for a file, a comparison and a page) and 2 changed (the key, the default kept) ([report](testing/reports/2026-12-16-p4.32.md)) | pass. **Not run on a phone or on Windows**: [MT-521 - MT-525](testing/manual.md#display-settings-and-settings-from-every-screen-p432) |
| P4.30 fix: diagrams readable in the dark theme | 1 browser check (the tree, a wardley anchor and C4 relations light in the dark theme, as Mermaid draws them in the light), every diagram of two sample files looked at in the dark ([report](testing/reports/2026-12-16-p4.30.md#fix-what-mermaid-writes-in-a-fixed-dark-ink)) | pass. **Not run on a phone or on Windows**: MT-513 |
| P4.31: charts in Markdown, Plotly loaded when needed | 8 Node tests (the block, the JSON's mistakes, 2D or 3D, the page's colours, touch, the defaults, no cloud, compared whole), 5 browser checks (a flat chart, the dark theme, a comment, the export, a 3D chart with its cover), 1 changed (every sample file with only its intended errors), 1 desktop test (every viewer text has a desktop text) ([report](testing/reports/2026-12-16-p4.31.md)) | pass. **Not run on a phone or on Windows**; the load time on a phone and a WebView without WebGL were not tried: [MT-515 - MT-520](testing/manual.md#charts-in-markdown-p431) |
| P4.30: every Mermaid diagram, the full build only when needed | 4 Node tests of the choice, 2 browser checks (the small build alone; a kind neither knows), 1 changed (the mind map drawn), every sample file with only its intended errors ([report](testing/reports/2026-12-16-p4.30.md)) | pass. **Not run on a phone or on Windows**; the full build's load time on a phone was not measured: [MT-510 - MT-514](testing/manual.md#every-kind-of-mermaid-diagram-p430) |
| P4.29: the inline comparison under the line, its setting, its export | 5 Node tests of the drawing, 2 browser checks (a table and a long comparison, the export in both inline layouts), 1 JVM test widened ([report](testing/reports/2026-12-16-p4.29.md)) | pass. **The menus were not pressed** on a phone or on Windows: [MT-504 - MT-509](testing/manual.md#two-inline-layouts-of-a-comparison-p429) |
| P4.28: the page on GitHub of a folder, a file, a comparison, a history, a commit's changes | 4 JVM tests of the addresses, 1 desktop test of the key ([report](testing/reports/2026-12-15-p4.28.md)) | pass. **No page was opened on github.com**, and the menus were not pressed: [MT-497 - MT-503](testing/manual.md#open-on-github-where-the-user-is-p428) |
| P4.27: Back to where the list and the page were | 1 JVM test of the tab's entries; 1 browser check: a page with diagrams opened again at its kept position, found at the same heading once they were drawn ([report](testing/reports/2026-12-15-p4.27.md)) | pass. **The screens were not run** (the emulator was not used), nor the desktop by hand: [MT-488 - MT-496](testing/manual.md#back-returns-to-where-the-page-and-the-list-were-p427) |
| P5.6: the MSI, its trimmed Java runtime, Chromium's policies | JVM tests of the desktop (5 new); Chromium's network log of the smoke run under Xvfb, nine runs with policies and switches; the smoke run from the packaged app on its own trimmed runtime ([report](testing/reports/2026-12-15-p5.6.md)) | pass under Xvfb: no Google host in the network log of the whole smoke run; the packaged app passed every step, with Arabic dates, the Arabic code page and TLS. On Windows the first run still found `www.google.com` (a policy that Windows did not apply); the fix sends Google's base address to a reserved name and stops connections ahead. On Windows, after the fix, Chromium's network log held only the two reserved names; the MSI installed, but to a folder without its backslash; with the backslash kept, WiX refused the folder inside `Programs` (ICE64), so the program goes to `%LOCALAPPDATA%\Docs RTL Reader`; there it was installed and ran, its lines lost for want of a console, fixed after. On `b300117` the MSI was installed on Windows, the installed program passed the whole smoke on its own runtime and asked only the reserved names, and it was uninstalled. **Not used on Windows by hand** ([MT-480 - MT-487](testing/manual.md#the-desktop-app-the-installer-p56)) |
| P5.5: the desktop's shortcuts, right-click menus and panes resized by dragging | JVM tests of the desktop (11 new), one of them a real drag by the mouse in a scene laid out right to left; the smoke run under Xvfb right-clicks a link in the viewer, copies it from its menu and keeps a width; the menu and the window captured and looked at ([report](testing/reports/2026-12-15-p5.5.md)) | pass. **Not run on Windows with a person**: [MT-462 - MT-479](testing/manual.md#the-desktop-app-keyboard-and-mouse-p55); the keys pressed with the focus in the viewer are only reported by the Windows job |
| P5.4: the desktop's updates in the background, its notification area and notification, the last update's files | JVM tests of the desktop (5 new); the smoke run under Xvfb checks a repository changed after its clone, is told once, and opens its list; the list, the settings and the icon captured and looked at; the app run under Xvfb for 90 seconds ([report](testing/reports/2026-12-15-p5.4.md)) | pass. **Not run on Windows with a person**: [MT-451 - MT-461](testing/manual.md#the-desktop-app-updates-in-the-background-p54); the notification area and Windows' notification only reported by the Windows job |
| P5.3, second part: the desktop's comments, read, written and sent | JVM tests of `core` (6 new, the queue, the reading and the marks shared with Android) and of the desktop (3 new); the smoke run under Xvfb chooses a paragraph by a click, saves a comment and clicks its badge; the panes captured and looked at ([report](testing/reports/2026-12-15-p5.3-comments.md)); the Android app compiles over the shared code | pass. **Not run with the real GitHub on Windows**: [MT-435 - MT-450](testing/manual.md#the-desktop-app-comments-p53); the Android app not run on a device after the move |
| P5.3, first part: the desktop's account, token, private repositories, issues and pull requests | JVM tests of `core` (2 new) and of the desktop (4 new); the smoke run under Xvfb keeps a token and draws an issue page; the account window, the lists, a pull request's files and the reply pane drawn offscreen and looked at ([report](testing/reports/2026-12-15-p5.3.md)); the Windows `desktop` job checks the token is encrypted | pass. **Not run with the real GitHub on Windows**: [MT-423 - MT-434](testing/manual.md#the-desktop-app-github-issues-and-pull-requests-p53) |
| P4.26: the lists, the page, a pull request's files, a reply, links, without an account | JVM tests against the fake GitHub (8 new); 1 browser check of a page drawn from its text | pass. **The screens were not run** (the emulator was not used), **nor the real GitHub**: [MT-412 - MT-422](testing/manual.md#the-repository-on-github-its-issues-and-pull-requests-p426) |
| P4.25: the stops of a comparison, the strip of dots, the counter, F7 | Node tests (3 new); 4 browser checks on a comparison with every kind of change, after a scroll by hand and in code; the strip screenshot; the desktop smoke under Xvfb | pass; the desktop moved to the first change of 4 and read 4 dots. **The app was not run** (the emulator was not used): [MT-406 - MT-411](testing/manual.md#moving-between-changes-and-their-dots-p425) |
| P4.24: a nested list item by item, a code fence line by line, a link's address as one word | Node tests (4 new, failing on the code before); the owner's README comparison with `92b903b` and 56 comparisons of this repository's documents in Node, before and after; the list and the fence screenshot in Chromium; the viewer check | pass; no block of the README shown old then new (2 before), 1 of the 56 comparisons (8 before). **The app was not run** (the emulator was not used): [MT-401 - MT-405](testing/manual.md#a-changed-nested-list-and-a-code-fence-p424) |
| P5.2: history and comparisons (first part); tabs, search, find in the file and settings (second part); the files tree, local files and export (third part); quick notes (fourth part), on the desktop | JVM tests of `core` (13, 2 and 3 new) and of the desktop (7, 2, 4 and 3 new); the real app run under Xvfb on this repository: a file, its history, a comparison from it, a text search and its hit opened with the find bar on the word, the page exported, a local copy shown in the tree, a note written on a highlighted word and drawn on it ([first part](testing/reports/2026-12-14-p5.2.md), [second part](testing/reports/2026-12-15-p5.2.md), [third part](testing/reports/2026-12-15-p5.2-files.md), [fourth part](testing/reports/2026-12-15-p5.2-notes.md)); the Windows `desktop` job runs the same | pass. **The app was not run on Windows by hand**: [MT-364 - MT-371](testing/manual.md#the-desktop-app-history-and-comparisons-p52), [MT-372 - MT-380](testing/manual.md#the-desktop-app-tabs-search-find-in-the-file-settings-p52), [MT-381 - MT-390](testing/manual.md#the-desktop-app-the-files-tree-local-files-export-p52), [MT-391 - MT-400](testing/manual.md#the-desktop-app-quick-notes-p52) |
| Viewer (rendering, direction, diff, links) | Node tests | pass |
| Git layer | JVM tests against repositories created on disk | pass |
| Git layer on Android's runtime, debug and R8 builds | Instrumented test on an Android 9 emulator, cloning over `git://` from the host | pass |
| The app end to end | [Manual cases MT-01 - MT-11](testing/manual.md) on the same emulator, R8 build | pass |
| Old system WebView | The emulator's WebView 66 | pass after fixes |
| GitHub client, credentials only to GitHub, private clone and update | JVM tests against a [fake GitHub server](testing/README.md#fake-github) (REST and git over HTTP) | pass |
| Token store on the Android Keystore, debug and R8 builds | Instrumented test on the emulator | pass |
| Sign-in, sign-out and every refusal message | [Manual cases MT-14 - MT-22](testing/manual.md) on the emulator against the fake server | pass |
| Comment store, line tracking between versions, placement | JVM tests | pass |
| Picking blocks and lines, comment marks in the viewer page | [Viewer check](testing/README.md#viewer-check) in headless Chromium | pass |
| Writing, editing, deleting comments; restart; update that moves or changes the lines | [Manual cases MT-25 - MT-37](testing/manual.md) on the emulator (debug; the restart case also on R8) | pass |
| Choosing the form of a comment, what is sent in each, positions in a diff, each refusal | JVM tests against the fake GitHub serving a real git repository | pass |
| Sending from the app: the three forms, a suggestion on several lines, the queue without a connection, a refusal, a revoked token, *Send all*, signed out | [Manual cases MT-39 - MT-51](testing/manual.md) on the emulator against the fake server (debug build; saved send state also read by the R8 build) | pass |
| P4.23: one note on several phrases | JVM tests of the phrases, their versions and the old file (2 new, 1 changed); the viewer check: a phrase added while a note is written and dropped alone, a note on two phrases with their order, the tap that brings them out, the state of each (1 new, 1 changed); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-359 - MT-363](testing/manual.md) |
| P4.22: a table row shown old then new | Node tests of the split mark, the paired row, the order of replaced rows and the paragraph (5 new, 1 changed); the viewer check: the row inline and side by side (2 new); the tables and 33 paragraphs of the owner's exported comparison rebuilt and compared again ([report](testing/reports/2026-12-14-p4.22.md#on-the-owners-page)) | pass. **The app was not run** (the emulator was not used): [MT-356 - MT-358](testing/manual.md) |
| P4.21: quick notes | JVM tests of the notes' store, tracking and placement (7 new); Node tests of the matching (7 new); the viewer check: a phrase highlighted and kept while written, notes of an old version on the new one and in a comparison inline and side by side, an export without them (5 new); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-346 - MT-355](testing/manual.md) |
| P4.20: the tree in every folder; the export's layout and details | A JVM test of the name without the versions (1 new); the viewer check: a comparison shown in one layout and exported in the other, both ways, and a page without the repository's details (2 new); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-339 - MT-345](testing/manual.md) |
| P4.19: forward; the files tree; a page exported | JVM tests of the tree and of the page's name and parts (8 new); Node tests of the page (8 new); the viewer check: a comparison, images and links, folded code and raw HTML that tries to run a script, each exported and opened alone (4 new); the export of seven documents opened from a file, nothing asked from outside ([report](testing/reports/2026-12-14-p4.19.md#export)); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-321 - MT-338](testing/manual.md) |
| P4.18: comparing two files; the menus of a long press | JVM tests of the rules and of the saved tab (7 new); the viewer in Chromium on four comparisons of two files, two with a local file ([report](testing/reports/2026-12-14-p4.18.md#viewer)); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-306 - MT-320](testing/manual.md) |
| P5.1 fix: what Chromium asks Google at start | The real app under Xvfb with Chromium's network log ([report](testing/reports/2026-12-14-p5.1.md#google)); a JVM test of the switches | the network clock and the spelling dictionary stopped. **Two requests are still sent** (the profile's Google accounts, a check of Chrome's AI mode): to stop with Chrome policies in P5.6 |
| P5.1: the desktop app (Compose window, embedded Chromium, the viewer) | JVM tests (12 new); the real app run under Xvfb on Linux on four files: README, formulas, diagrams, images ([report](testing/reports/2026-12-14-p5.1.md)); `:app:assembleDebug` and lint with `:desktop` in the build | pass; on Windows (CI): the app drew `README.md` right to left in both drawing modes, and the MSI was built. **Not used on Windows by hand**: [MT-296 - MT-305](testing/manual.md#the-desktop-app-p51) |
| P4.17: the layout chosen in the ⋮ of a comparison; a file wrapped in an unclosed `<div dir="rtl">` side by side | Node tests (5 new); a browser check of a wrapped file side by side at 1000 px; this repository's README compared side by side in Chromium before and after the fix ([report](testing/reports/2026-12-14-p4.17.md#readme)); the debug build and lint | pass. **The app was not run** (the emulator was not used): [MT-292 - MT-295](testing/manual.md) |
| P4.5: the viewer-core fixes carried to the VS Code extension (commit `d04c2d9` of [markdown-rtl-diff](https://github.com/Ehab-Shweiki/markdown-rtl-diff)) | The extension's unit tests (23 new) and its VS Code integration test in VS Code 1.150.0; the sample's diff drawn with the extension's styles | pass. **The side preview's diff was not looked at inside VS Code**: [MT-289 - MT-291](testing/manual.md) |
| P4.13: a changed list compared item by item, a changed block paired with the most alike | Node tests (15 new); the browser check of the comparison sample, inline and side by side, with its screenshots | pass. **The app was not run** (the emulator was not used): [MT-285 - MT-288](testing/manual.md) |
| P4.16: local files added by hand outside git, with their badge, in the folders and the viewer | JVM tests of names, paths, writing, listing, deleting and the tab (5 new); the debug build and lint | pass. **Picking, the badge, the viewer and deleting were not run** (no emulator): [MT-276 - MT-284](testing/manual.md) |
| P4.15: where a repository is kept, its size, the path copied | JVM tests of the layout and the count, one on a real clone (2 new); the debug build and lint | pass. **The dialog was not run** (no emulator): [MT-272 - MT-275](testing/manual.md) |
| P4.14: folders for the repositories: create, rename, remove, move, the order, a folder's page | JVM tests of the rules and of saving them (5 new); the debug build and lint | pass. **The home screen was not run** (no emulator): [MT-264 - MT-271](testing/manual.md) |
| P4.1: background updates, what changed since the repository was last opened, the notification | JVM tests of the decisions, one on real clones (5 new); debug and release builds, the API scan | pass. **The job, the schedule and the notification were not run** (no emulator): [MT-254 - MT-263](testing/manual.md) |
| P4.12: sample documents of every part of the viewer; a wide diagram scrolls, a broken one says where | The browser check opens every sample and counts its errors (2 new), screenshots of the long ones | pass. **The samples were not opened in the app** (no emulator): [MT-248 - MT-253](testing/manual.md) |
| P4.11: find in the open file, a result of the search opening its file with the search done | Node tests of the matching (5 new), a JVM test of what the tab keeps, the browser check (4 new) | pass. **The bar and the folder screen were not run** (no emulator): [MT-235 - MT-247](testing/manual.md) |
| P4.10: regex, whole word and match case in the search in files | JVM tests of the matching, one on a real git repository (6 new) | pass. **The pane was not run** (no emulator): [MT-227 - MT-234](testing/manual.md) |
| P4.3: formulas (KaTeX) and diagrams (Mermaid), loaded only when needed | Node tests (7 new) and the browser check under the page's own policy (5 new), screenshots in both themes | pass. **The app was not run** (no emulator), nor an old WebView: [MT-216 - MT-226](testing/manual.md) |
| P4.4: side-by-side comparison on a wide page, the layout setting | Node tests (6 new), a JVM test, the browser check at 400 and 1000 px (4 new) | pass. **The app was not run** (no emulator), nor a tablet: [MT-208 - MT-215](testing/manual.md) |
| P4.9: fitting tables to the screen or a factor of it, a column's width kept per file | Node tests of the widths (9 new), JVM tests of what is kept (5 new), the browser check at a phone's width (8 new) | pass. **The app was not run** (no emulator): [MT-196 - MT-207](testing/manual.md) |
| P4.8: search for text inside files at the open version | JVM tests of the matcher and the scan, two on a real git repository (7 new) | pass. **The screen was not run** (no emulator), **nor the time of a scan on a phone**: [MT-185 - MT-195](testing/manual.md) |
| P4.7: a long press on a part of the path copies the path up to it | JVM tests of the text chosen (4 new) | pass. **The bar and the clipboard were not run** (no emulator): [MT-179 - MT-184](testing/manual.md) |
| P4.2: search by file and folder name, at a commit and while comparing | JVM tests of the search and one on a real git repository (8 new) | pass. **The screen was not run** (no emulator): [MT-169 - MT-178](testing/manual.md) |
| P4.6: sorting the repositories by date added, last opened or name | JVM tests of the order and of saving it (6 new) | pass. **The button and the menu were not run** (no emulator): [MT-163 - MT-168](testing/manual.md) |
| P3.15: taking back an element added to a comment | browser check of the viewer side (1 new) | pass. **The panels were not run** (no emulator): [MT-156 - MT-162](testing/manual.md) |
| P3.14: a comment the app sent, read back, keeps the app's look | JVM test of the matching (1 new) | pass. **The screens were not run** (no emulator): [MT-151 - MT-155](testing/manual.md) |
| P3.13: issues that link a line, the pull request's conversation, replies to both | JVM tests against the fake GitHub serving a real git repository (19 new) | pass. **The screens were not run** (no emulator), **nor the real GitHub**: [MT-142 - MT-150](testing/manual.md) |
| P3.12: commits between, cumulative counts, commit numbers on the branch | JVM test on a real git repository | pass. **The screens were not run** (no emulator): [MT-128 - MT-141](testing/manual.md) |
| P3.11: a file of a commit's tree as a comparison, counts in *History*, the full title | JVM test of the counts on a real git repository | pass. **The screens were not run** (no emulator): [MT-121 - MT-127](testing/manual.md) |
| P3.10: *Send all* as one review, several elements and a sentence in one comment | JVM tests against the fake GitHub; the browser check for the page side | pass. **The screens were not run** (no emulator): [MT-112 - MT-120](testing/manual.md) |
| P3.9: a changed table row by row, a deleted row in place | Node tests and the browser check | pass. The WebView was not run: [MT-106 - MT-111](testing/manual.md) |
| P3.8: line counts, the list of a commit's files, the file filters, the tree of changes | JVM tests on real git repositories | pass. **The screens were not run** (no emulator): [MT-97 - MT-105](testing/manual.md) |
| P3.7: comments of every commit of the repository read, a whole-commit comment kept, the pull request number returned | JVM tests against the fake GitHub; the theme in the browser check | pass. **The screens of P3.7 were not run** (no emulator that session): [MT-90 - MT-96](testing/manual.md) |
| Reading review and commit comments, turning them into lines, replies, the saved copy | JVM tests against the fake GitHub, a second user writing the comments | pass |
| Comments from GitHub in the app: badges, the discussion panel, a reply sent and read back once, offline, restart, lines that moved or changed, a missing permission, signed out | [Manual cases MT-53 - MT-63](testing/manual.md) on the emulator against the fake server (debug build) | pass |
| Sign in with GitHub: the device flow, the refresh, the session that renews | JVM tests against the fake GitHub | pass |
| Sign in with GitHub in the app: the code, approval, cancelling on either side, a private clone, a token ended on GitHub, restart, a permission withdrawn, the token way | [Manual cases MT-65 - MT-74](testing/manual.md) on the emulator against the fake server (debug build) | pass |
| The repositories of the account: listing for a pasted token and for a sign-in, pages, cloning only what the app was given | JVM tests against the fake GitHub | pass |
| *Add repository* in the app: the list after a sign-in, a tap to clone, choosing more on GitHub, the filter, a link to another host, a shared link, the refusals | [Manual cases MT-76 - MT-88](testing/manual.md) on the emulator against the fake server (debug build) | pass |
| The app on a real phone with a repository from GitHub | the owner, 2026-12-06 ([MT-12, MT-13](testing/manual.md)) | "works excellently" (no detail given) |
| APIs above minSdk | [API scan](testing/README.md#api-level-scan) of the release APK | only guarded references |

<a id="waits-for-the-owner"></a>
## What waits for the owner

| # | What | Why it needs the owner |
| --- | --- | --- |
| 1 | On the phone: use the app again the day after a sign-in (the token renews itself), and withdraw the GitHub App's permission on github.com ([MT-75](testing/manual.md)) | The renewal and the withdrawal were seen against the fake server only |
| 2 | On the desktop, now that [P5.3 - P5.6](roadmap/phase-5-desktop.md#p53) are built: one run of the MSI attached to 0.3.6 on the owner's Windows machine, the sign-in to GitHub included, the installer's cases [MT-480 - MT-487](testing/manual.md#the-desktop-app-the-installer-p56) with it | The Windows CI job runs the app on Windows, but not with the owner's account or screen |
| 3 | Sign in with a real **token** and clone a private repository, try *Create a token* ([MT-23, MT-24](testing/manual.md)); and accounts on the real GitLab, Bitbucket and Codeberg, two GitHub accounts, each repository with its own ([MT-589 - MT-602](testing/manual.md#accounts-on-several-sites-p443)) | The token way was verified against a fake server, the other sites against recorded answers only. A real token must never be given to a session or committed |
| 4 | **Send the other forms to the real GitHub** from the phone: a review comment, a suggestion on two lines, a commit comment ([MT-52](testing/manual.md)); an issue was sent and read back already; tell the session what github.com shows | The three forms were exercised against a fake server written from GitHub's documentation, in particular a review comment bound to a commit that is not the newest of the pull request |
| 5 | **Answer comments on the real GitHub**: write a review comment and a commit comment on github.com, *Update* in the app, reply to both, then push a change to a commented line ([MT-64](testing/manual.md)); also an issue holding a copied permalink to a line and a comment in the pull request's *Conversation* tab ([MT-142 - MT-147](testing/manual.md)) | The names of the fields GitHub sends were taken from its documentation, and the fake server was written from the same reading |
| 6 | Write a comment **in Arabic** on the phone, and look at the comment panels in the dark theme ([MT-38](testing/manual.md)) | `adb` cannot type Arabic into the emulator; only Latin text was typed there |
| 7 | Decide the next version: raise `versionName` and `versionCode`, write `docs/releases/<version>.md`, and push to the default branch (or *Actions* -> *release* -> *Run workflow*, with *dry_run* first). `0.2.0`, `0.2.1`, `0.3.0`, `0.3.1`, `0.3.2`, `0.3.3`, `0.3.4`, `0.3.5` and `0.3.6` are published | A release is the owner's call; `0.2.1`, `0.3.0`, `0.3.1`, `0.3.2`, `0.3.3`, `0.3.4`, `0.3.5` and `0.3.6` were published because the owner asked for them |
| 8 | The viewer-core fixes carried to the VS Code extension ([P4.5](roadmap/phase-4-polish.md#p45), commit `d04c2d9`) and the display features of P4.3, P4.4, P4.17 and P4.22 (formulas and diagrams, side by side, the layout choice, a changed table row shown old then new; commit `879e108`) are on its branch `claude/android-docs-review-app-o86ym0`, not in its `main`: [pull request #2](https://github.com/Ehab-Shweiki/markdown-rtl-diff/pull/2) to its `main` is open, to merge (#1 was closed in its favour); then publish its 0.3.0 again when you decide | Merging and publishing the extension are the owner's calls |
| 9 | On the GitHub App's page (`https://github.com/settings/apps/docs-rtl-reader/permissions`): add *Account permissions -> Gists: Read and write* and *Repository permissions -> Contents: Read and write*, accept them as the installation's owner, then try notes through GitHub ([MT-634 - MT-639](testing/manual.md#notes-through-github-p452)) and a pull request and a commit from the app ([MT-648 - MT-652](testing/manual.md#adding-files-to-the-repository-on-github-p455)) ([github-app.md](github-app.md)) | Only the app's owner can change its permissions; both features were exercised against a fake GitHub only |

Done by the owner on 2026-12-06: the APK on a real phone ("works excellently"), and
the tag `v0.1.0` (CI attached the APK and the bundle to the release). On 2026-12-08: the
GitHub App registered, its client id and slug `docs-rtl-reader` in `gradle.properties`
([the steps](github-app.md)). From 2026-12-09: the sign-in with the code and the account's
repositories on the real GitHub, a private repository, and a comment sent from the app and
read back (what led to P3.11, P3.13 and P3.14).

## Known limits

- On a site other than GitHub, a commit's or a comparison's page opens at its top, not at the file; Bitbucket's
  file links mark lines in its source view only. A site whose kind is not known (not GitHub, GitLab,
  Bitbucket, Gitea, Forgejo or Codeberg, and without one of these in its server's name) opens the
  repository's page wherever one is ([P4.33](roadmap/phase-4-polish.md#p433)).
- Charts are drawn only from the traces of Plotly's 2D and 3D parts: a `sankey`, a `treemap` or a map
  shows a line naming it. A 3D chart needs WebGL, and on a touch screen a tap before it turns. A
  document with a chart waits for its part to load (1.4 MB, and 1.75 MB more for 3D)
  ([P4.31](roadmap/phase-4-polish.md#p431)).
- A document with one diagram that needs the full Mermaid build (5.8 MB) waits for it to load before
  its diagrams are drawn; `zenuml` is not drawn (a separate plug-in, not in Mermaid)
  ([P4.30](roadmap/phase-4-polish.md#p430)).
- Under the line, the old and the new line of one change are two stops of the arrows, not one
  ([P4.29](roadmap/phase-4-polish.md#p429)).
- *Open on GitHub* opens the branch's tip by the branch's name, so a copy not updated may differ from
  the page; two different files open the new one, since GitHub compares no two files; a local file
  opens its folder ([P4.28](roadmap/phase-4-polish.md#p428)).
- Back returns a list to its row only if the list has as many rows when it comes back (a folder
  changed by an update may not); a list read in the background is waited for 3 s at most. On the
  desktop the history, the changes and the issues are panes, not entries of the tab, so they do not
  move ([P4.27](roadmap/phase-4-polish.md#p427)).
- No automated test runs the Compose screens: they are checked by the
  [manual cases](testing/manual.md) only (a crash in the comment form was found that
  way in P3.2). A Compose UI test for the comment flow is still worth adding.
- A draft being typed is lost if the app is closed before *Save*.
- Waiting comments are sent **while the app is open** (on *Send*, when the network
  comes back, after a sign-in), not in the background.
- The release build talks to the real GitHub only, so the automated runs of sending and
  reading comments are on the **debug** build against the fake; on the release build the
  owner sent a comment and read it back on the real GitHub.
- Comments on GitHub are read **when the repository is updated** (and when a commit is
  shown), not in the background. Comments on the old side of a diff, on a whole file
  or a whole commit, and issues that link no line of a file are not shown on a file, and
  nothing says they exist there (they are in the repository's lists of issues and pull
  requests since [P4.26](roadmap/phase-4-polish.md#p426)). At most
  1000 review comments of a pull request are read. A discussion cannot be resolved,
  and someone else's comment cannot be edited, from the app.
- Issues and pull requests (P4.26): an issue cannot be opened, closed, labelled or reacted to
  from the app, and a pull request cannot be reviewed, approved or merged; a reply is a comment on
  the conversation. At most 1000 comments, 1000 reviews and 1000 review comments of each are read. Images
  that GitHub keeps for a private repository need the browser's session, so they may not show.
  The desktop shows them too (P5.3).
- A sent comment cannot be edited or deleted on GitHub from the app; if GitHub's answer
  is lost on the way back, sending again makes a duplicate.
- A pull request opened **from a fork** is not found: the app looks for the branch in
  the repository it cloned.
- The list of the account's repositories is read when *Add repository* opens, not
  stored; at most 1000 are read; it has no search on GitHub's side, only a filter by
  name over what was read.
- A sign-in to GitHub started when the app is then killed in the background must be
  started again; *Remove* deletes an account's tokens from the device but cannot revoke them
  on its site ([ADR-0006](adr/0006-github-app-sign-in.md)).
- Accounts are supported on GitHub, GitLab, Bitbucket, Codeberg and Gitea or Forgejo, over `https`
  only; other hosts, and servers over `http`, are cloned when they are public. Comments, issues and
  pull requests are GitHub's alone. Bitbucket's list of repositories goes through the account's
  workspaces; when it fails, a link still clones ([ADR-0013](adr/0013-accounts-on-several-sites.md)).
- Large repositories: a full clone of a big history is slow on a phone; the shallow
  option exists for that.
- The desktop app checks in the background only while it runs (its window open or in the
  notification area), not from the start of Windows until it is opened, and does not tell a metered
  connection ([P5.4](roadmap/phase-5-desktop.md#p54)). Its log shows a few lines `Exception in thread "AWT-EventQueue-0"` at start,
  with no stack trace, from before P5.3; the app runs on (the smoke run of P5.5 printed more of them when it sent keys
  straight to Chromium's offscreen window). The shortcuts pressed with the focus in the viewer go through Chromium's
  keyboard handler, which no automated run here could press keys into ([P5.5](roadmap/phase-5-desktop.md#p55)); the
  Windows job reports it. Outside Windows it keeps the token in a file only its
  owner can read, not in a store of the system; the app is not shipped for those systems. On Android the check in
  the background runs when the system lets it, which can be later than the chosen interval
  while the phone saves its battery.
- The MSI is not signed: Windows' SmartScreen warns on its first run (*More info* → *Run anyway*) until the
  owner adds a code-signing certificate ([releases](releases/README.md#windows)); the program inside it is
  not signed even then. A later version installs over the installed one; the same version again does not
  (uninstall it first). The install is large: Chromium's files are carried as they are (the Windows job's files, the MSI with
  its screenshots, are 296 MB). The embedded
  Chromium still makes its request for Google accounts at start, to a reserved name that no server
  answers, and tries it again a few times; behind a proxy that proxy is asked for the name
  ([P5.6](testing/reports/2026-12-15-p5.6.md#google)).
