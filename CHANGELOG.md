# Changelog

Changes that a user or a developer of the app can notice, newest first. The format
follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); entries of a version
in progress are grouped by [step](docs/roadmap/README.md).

## [Unreleased]

### P6.1 The Windows app in Tauri, first step; the old app is RepoLens RTL Classic

- **Windows:** a new app, built with Tauri over WebView2 (the Chromium that comes with Windows) and the same
  viewer as Android: it opens a folder and draws its README, right to left, in Arabic or English, light or dark,
  with the colours of the Android app. Its installer `repo-lens-rtl-<version>.exe` installs it for the user,
  without an administrator. It is the first step of [phase 6](docs/roadmap/phase-6-native-windows.md).
- **Windows:** the current app is now called *RepoLens RTL Classic*, `repo-lens-rtl-classic-<version>.msi`,
  installed in `%LOCALAPPDATA%\RepoLens RTL Classic`; it updates 0.3.6 in place and keeps its data. Both
  installers are attached to each release.

### P4.58 Import a folder

- **Both apps:** import a repository from a folder on the device. A folder with a git repository is read
  from its commits and updated from them; a folder of files is saved as snapshots, one more each time an update
  finds a change. Nothing is written in the folder.
- **Android:** *Import a folder from the device* on the Add screen. **Windows:** the folder button in the
  repositories panel, dragging a folder onto the window, or pasting its path in the link field.

### P4.57 Colour themes

- **Both apps:** *Colours* in Settings: the device's colours (Android 12 and later) or Blue, Green, Purple,
  Orange, Rose and Paper. The document's links take the colour; *Paper* gives a warm page for reading.
- **Windows:** the screens take the same colours as the phone instead of Material's pale default.

### P5.13 A clone from the accounts window no longer hangs

- **Windows:** adding a repository from the accounts window no longer stays at *100%* with *Cancel* doing
  nothing. The window's closing cancelled the wait for the clone. Clones and updates now run apart from any
  window, the bar says *Opening…* once the download is over, and *Cancel* works.

## [0.3.6] - 2027-01-02

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.6.md](docs/releases/0.3.6.md). It carries P4.56 (a pull
request from the account's fork, local files sent to a gist), the fix of 0.3.5's Windows app, which
did not start (P5.11), and what the phone gained after 0.3.4 on the Windows app too (P5.12). The
GitHub App has had *Gists* and *Contents: Read and write* since 2027-01-02.

### P5.12 What the phone gained, on the Windows app too

- **Windows:** links in a document follow the version shown and keep their lines; the file filter; deleting
  a repository asks first; a folder updates its own repositories; the file history's options, line counts,
  commit numbers and a reference chosen from the list; *Send to GitHub…*, *Delete…* and *Copy file link*
  above an open file; *Notes on GitHub…* in the notes menu; a comment's cut quote opens whole.
- **Both:** *Create a token* opens GitHub's fine-grained page with every permission the app uses.
- **Android:** fixed a link inside an older version of a local file, which said the file was not found.

### P5.11 The Windows app starts again

- **Fixed: the Windows app of 0.3.5 did not start** (*Failed to launch JVM*). The installer's trimmed Java
  runtime lacked `java.net.http`, which the notes' sync through GitHub uses from the start. It is there now,
  every package build fails if the app uses a JDK module the runtime lacks, and CI starts the installed app
  as a user does. An error that still stops the app is shown in a window in Arabic and English and written to
  `startup-error.txt` in the app's data folder, instead of the launcher's empty message.

### P4.56 A pull request from a fork, and files sent to a gist

- **A pull request from a fork**: when the account may not write in the repository, local files go to a new
  branch in its fork (found or made), on top of the repository's current branch, and a pull request opens from
  it. If GitHub refuses the fork or the pull request for this sign-in, the app opens GitHub's fork page or its
  comparison page, where they are done in one click; no new permission is asked
  ([repo-upload.md](docs/repo-upload.md#a-pull-request-from-a-fork-p456)).
- **Local files sent to a gist**: one gist of the account per repository holds its local text files, without a
  commit; secret by default (public if chosen the first time), updated by each later send, its link shown with
  *Copy link*. Files that are not text are greyed out with the reason
  ([repo-upload.md](docs/repo-upload.md#a-gist-p456)). Android and Windows.

## [0.3.5] - 2026-12-30

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.5.md](docs/releases/0.3.5.md). It carries P4.49 - P4.55,
built after 0.3.4 (the history of a note, versions of local files, a file opened from outside the
app, notes through GitHub, a note's commits by their number and a cut text shown whole, the phone's
top bar clear of Back, and local files sent to the repository on GitHub as a pull request or a
commit). The GitHub App needs two more permissions for the new GitHub features: *Gists: Read and
write* and *Contents: Read and write* ([github-app.md](docs/github-app.md)).

### P4.55 Add files to the repository on GitHub

- **Local files go to the repository on GitHub, as a pull request or a commit**, in one commit for all the files
  chosen. Right after adding files the app offers *On this device only*, a pull request (the default; the local
  copies stay) or a commit on the branch (then the copy refreshes and the local copies now in the branch are
  removed); later from the folder's ⋮ and a local file's ⋮, and on Windows from the cloud button and the
  right-click menu. What GitHub does not allow is greyed out with its reason; a file changed on GitHub since
  the last refresh is never written over. The GitHub App needs **Contents: Read and write**
  ([repo-upload.md](docs/repo-upload.md)).

### P4.54 The phone's top bar never runs into Back

- **On a narrow phone the top bar's buttons no longer run over Back** (reported on the home screen, over the
  sort button). The bar keeps what fits, most used first, and the rest moves into ⋮ with names and icons; the
  count of unsent comments moves with it. The home screen, a repository's folders, the viewer, a comparison
  and an opened file; a wide screen shows every button as before.

### P4.53 A note's commits by their number; a cut text shown whole

- **A note names its commits by their number too**: `abc1234 #12`, as in History, in *First written on*,
  its earlier texts and the changes to its text. A shallow clone shows the id alone.
- **A text cut by *…* opens whole on a tap**, and folds on a second: a note's phrase and its context, a
  comment's quoted text, the first-written line and the writer's name; on Windows also a change's date and
  message.

### P4.52 Notes through GitHub

- **Sync notes between your devices** through one secret gist in your GitHub account: no commits and no
  server, each repository's notes encrypted on the device with a key from your passphrase.
- **Show a repository's notes to others** by a link: they see them read-only, with your name, in the same
  repository, with no account. *Stop sharing* ends the link.
- **Allowing gists** is explained in Settings -> *Notes* and in `docs/notes-sync.md`; *Create a token* now asks
  for the Gists permission too.

### P4.51 A file opened from outside the app

- **Open with** RepoLens on Android (file managers, downloads, *Share*) and on Windows (`.md`, `.markdown`,
  drop on the window, *Open a file…*): the file is shown in the viewer, outside every repository.
- **Opened again under the same name**, the one before is kept as a version to compare.
- **Save to repository…**: the file becomes a local file in a chosen folder of a repository.
- Windows: a second launch hands its file to the running window.

### P4.50 Versions of local files

- **A local file added again under its name becomes its new version**; the one before it is kept with
  its time, outside git, with no commit.
- **Versions** of a local file: compared with the current or the next one, or opened alone; *Add a new
  version* from any file.

### P4.49 The history of a note

- **A note keeps its earlier texts**, each with when it was written and the version shown then; a new
  version of the repository adds nothing.
- **First written on** a version and a date, in its panel.
- **Changes to the text it is on**: the commits that changed the element the note was written on.
- **History of each note** in Display: the latest, and the one before, or the last few.

## [0.3.4] - 2026-12-17

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.4.md](docs/releases/0.3.4.md). It carries P4.41 - P4.48,
built after 0.3.3 (accounts on several sites, the language, repositories by account, a renamed
repository followed, nothing marked that did not change in what is shown, the update in place of
0.3.3), and the Windows fixes after the owner's first look (P5.10).

### P5.10 Windows fixes after the first look

- **No white page** in the dark theme before a repository is added.
- **A clone cancelled at once**, and network operations give up after 90 s with no data.
- **The tray menu readable**, in the chosen language; **the app's own notice**, right to left in Arabic.
- **The installer asks about its shortcuts** on the desktop and in the Start menu.
- **Ctrl adds** several elements to a comment, or phrases to a note.
- **Menus and dialogs over the page** without hiding the window.
- **The mouse's back and forward buttons**, a **middle click** closes a tab, a click on the **strip of
  changes** goes to the change.
- **The viewer's bar**: the path once, the actions wrapped instead of cut.

### P4.48 A choice of language

- **Language**: *Settings*, *Language*: English or Arabic (and *As the device* on Android), applied
  at once with its direction, in both apps, including notifications, the tray menu and exported pages.

### P4.47 A repository renamed on its site is followed

- **Renamed repositories followed**: after an update, once a day, the repository's site is asked for
  its name; a renamed or moved repository takes its new link and name, its copy fetches from the new link,
  and nothing in it is lost. GitHub, GitLab, Bitbucket, Codeberg and Gitea, both apps.

### P4.46 Repositories by account, and their link shared

- **Repositories by account**: grouped by their account by default, with a coloured line and the
  account's name between groups, the chosen order inside each and the groups in the same order. *Group
  by account*, first in the sort menu, turns it off. Both apps.
- **Share repository link** beside *Open on …*: the share sheet on the phone; copy, copy as Markdown or
  mail on Windows.

### P4.45 What changed only where it does not show is not marked

- **A comparison marks only what shows**: a paragraph, list item or block whose link addresses changed,
  whose lines were wrapped again, or whose emphasis mark changed, is drawn as unchanged, with no colour,
  dot or stop. A file with only such changes says so in one line. Both apps.

### P4.44 The update keeps the app and its data

- **The next APK updates 0.3.3 in place**: Android's application id and the sideload key are those of
  0.1.0 - 0.3.3 again, so the repositories, notes, comments and the sign-in stay. The APK of P4.41 - P4.43
  is a separate app, to uninstall by hand ([ADR-0014](docs/adr/0014-update-in-place.md)).
- **0.3.3's GitHub sign-in becomes an account**, bound to its GitHub repositories, with no new sign-in.
- **The desktop moves 0.3.3's data** from `DocsRtlReader` to `RepoLensRTL` at its first start.
- **No scope warning for *Sign in with GitHub***: only a pasted classic token without *repo* is warned about.

### Records

- The repository is now `repo-lens-rtl` on GitHub; the links to it in the release notes and a test report use the new address.

### P4.43 Accounts on several sites

- **Accounts on GitLab, Bitbucket, Codeberg and Gitea**, and on a GitLab, Gitea or Forgejo server of
  one's own over `https`, beside GitHub's: private repositories clone and update, and an account's
  repositories are listed in *Add repository*. A token is created on the site with reading scopes
  only; Bitbucket takes the Atlassian email with an API token.
- **Several accounts**, on one site or on several. Each repository uses the one account bound to it,
  chosen by itself only when it is the only one on that server, or from the repository's menu
  (*Account*) and when adding it. No other account is tried in its place.
- **A token goes only to its own server**, never through a redirect to another, and **each is kept in
  its own encrypted file** (Android Keystore; Windows DPAPI).
- **Comments, issues and pull requests use the GitHub account of their repository.** A rejected token
  signs its account out and keeps its repositories; removing an account unbinds them.
- Both apps ([ADR-0013](docs/adr/0013-accounts-on-several-sites.md)).

### P4.42 The details of two files compared

- **The details of two different files compared follow the order of two versions**: the compared
  files (and their range when their versions differ), the repository, the old file and the new file
  (each its path and its version, or *local*), then the newer commit's author, date and message. Both
  apps.

### P4.41 Every name RepoLens

- **The application id and the packages are `io.github.ehabshweiki.repolens`**: Android installs it as
  a new app, without the data of 0.3.3 ([ADR-0012](docs/adr/0012-every-name.md)).
- **A new sideload key**, *RepoLens RTL sideload*.
- **Desktop:** the data in `%LOCALAPPDATA%\RepoLensRTL`, Chromium's policies under
  `Software\RepoLensRTL`; the MSI still replaces the installed program.

## [0.3.3] - 2026-12-16

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.3.md](docs/releases/0.3.3.md). It carries P4.37 - P4.40,
built after 0.3.2, the desktop app completed with what the phone had alone (P5.7 - P5.9), and the
app's new name, RepoLens RTL; its files are `repo-lens-rtl-0.3.3.apk` and `repo-lens-rtl-0.3.3.msi`.

### The name: RepoLens RTL

- **The app is called RepoLens RTL** on Android and on Windows ([ADR-0011](docs/adr/0011-app-name.md)).
- A release's files are `repo-lens-rtl-<version>.apk` and `repo-lens-rtl-<version>.msi`; the Windows
  program is installed in `%LOCALAPPDATA%\RepoLens RTL` and replaces the old one.
- The application id, the signing keys and the data stay, so both apps update in place.

### P4.40 The details of a title, and the history button

- **A comparison's details** start with the compared versions, then the repository, the path, the
  old and new versions, the author, the date and the newer's message, without the general line.
- **A file's details** in the same order: the repository, the path, the commit with its long and
  short ids, its number on the branch, the author, the date and the message.
- **History in the top bar** where the direction's button was; the direction is a page of ⋮.
- Desktop: the same details; *السجلّ* before the direction.

### P5.9 The desktop app: the open file

- **Compare with…** the last read version, a branch or any commit of the file, besides another
  file.
- **One file's direction**, as on the phone.
- **Table widths kept per file**, and the factor of a wide table chosen in the settings.
- **The path bar**: a click opens a folder, a right click copies the path up to it.
- **A link to a missing heading** says so.
- **Two files compared from the list or the tree.**

### P5.8 The desktop app: repositories

- **A branch or a shallow copy when adding**, and **the branch switched** from the repository's
  name or menu.
- **The order and folders of the repositories** in the sidebar, as on the phone's home screen.
- **Where a repository is stored**, with the sizes.
- **A clone or an update cancelled**, and **Update all**.
- **The account's repositories filtered** by name or description.

### P5.7 The desktop app: history and commits

- **The log** of the repository or of a folder in the sidebar, with each commit's counts, the
  cumulative counts up to a chosen reference, and the numbers on the branch.
- **A commit's files** beside what is opened: a list, a tree, or the whole commit with the changed
  files marked; the file filter and the totals; the comparison's details on its title.
- **Any two commits compared** from the log.

### P4.39 A file's history: a tap compares with the current version

- **A tap in a file's history** opens the file compared from that commit's version to the
  current one; a tap on the current row shows what its commit changed.
- **The current version is shaded** and tagged in the list, and is the reference of the
  cumulative counts; another row made the reference takes the shade, and taps compare with it.
- **Compare this file with another commit…** in a file's history compares that file alone between
  the two versions, not every file the commits changed.
- Desktop: the same click, shade and *another commit* in the history pane.

### P4.38 Two versions of one file, and the comparison's header

- **View old version, View new version** in the ⋮ of a comparison of two versions of one file,
  as a comparison of two files has; the old one only when the file was there.
- **The comparison's details** (a tap on its title) start with the repository and
  `#n abc → #m def` with the commits between them, then each side's id and title, then the rest
  and the newer commit's whole message.
- **Comparison details** in the long-press menu of a commit in *History*.
- Desktop: the two buttons in the viewer's bar, the details on a click on the title, and
  *وصف المقارنة* in the history's menu.

### P4.37 Comparison colours, the menu's icons on the left, fewer display settings

- **No dark box inside a change.** Inline code, code blocks and table headers have translucent
  backgrounds, so the green or red of a change shows through; code inside or around a changed word
  takes the word's colour.
- **The icons of an open file's ⋮ are at the far left** in English as in Arabic.
- **Settings → Display** keeps the text, the comparison's layout, inline way and strike, and the
  notes shown. The history's counts and numbers, the added and removed lines, the lists beside a
  file and a comparison are chosen where they are used; **list or tree** is two buttons above a
  commit's changed files.
- **A comparison always marks the changed words**; the choice of margin bars alone is removed.
- Desktop: the settings lose the comparison's detail and the tree beside a file.

## [0.3.2] - 2026-12-16

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.2.md](docs/releases/0.3.2.md). It carries P4.24 - P4.36,
built after 0.3.1, and is the first version with the desktop app's Windows installer
(`docs-rtl-reader-0.3.2.msi`), P5.2 - P5.6, beside the APKs.

### P4.36 Open a saved export

- **A tap on the message after an HTML export is saved opens the file**, in the browser, on Android
  (or its *Open* button) and on the desktop (a click on the message bar).

### P4.35 Movable viewer buttons, and go to a local note

- **The buttons over the viewer move** (Android): *Add a note* and *Add a comment* are dragged
  anywhere over the viewer and stay there, for every file; a tap is still a tap. By default they are
  at the bottom left, in Arabic as in English.
- **Go to a note**: a local note the viewer drew has *Go to* beside *Edit* and *Delete*, on both
  apps; the viewer scrolls to its phrase in the middle and marks it.

### P4.34 The file's menu: icons, groups, and the same names

- **Icons in the file's ⋮ menu**, the same as elsewhere in the app, at the far left of each item in
  Arabic.
- **The menu in groups**, the frequent first: the view, the file, the notes, the path and links,
  the repository. The comparison's layout and the notes shown open a page of the same menu, their
  value under their name.
- **The same names**: *View text diff* and *View rendered* switch a comparison, as *View source* and
  *View rendered* a file.
- The desktop's bar gets the same switches, in place.

### P4.33 The repository's own site, and a path with its repository

- ***Open on GitHub* follows the repository's site** and is named after it: *Open on GitLab*,
  *on Bitbucket*, *on Codeberg*, *on Gitea*, *on Forgejo*, or the server's name. It opens the
  folder, the file and its lines, the history, the commit or the comparison in that site's own
  links; an unknown site opens the repository's page. A repository not on GitHub had no button.
- **A copied path starts with the repository's name**, from *Copy path* and from the path bar.
- The desktop's button, Ctrl+Shift+G and its right-click menus do the same.

### P4.32 Display settings, and Settings from every screen

- **Settings in tabs**: Display, Account and General. Display holds every display option: the
  text, the comparison, and the lists and panels.
- **Strike through removed text** can be turned off: removed text then shows in its red colour
  alone, in the page and in its export.
- **Settings is the last item of every screen's ⋮ menu**, and Back returns to that screen. A
  message asking to sign in opens it on the Account tab.
- The desktop's settings get the Display and General tabs and the same switch.

### P4.30 fix: diagrams readable in the dark theme

- The file tree diagram was black on the dark page; its names and lines are light now. So are a
  wardley map's anchor and C4's relations, which Mermaid also draws in a fixed dark ink.

### P4.31 Charts in Markdown

- **A ```` ```plotly ```` block draws an interactive chart** from Plotly's JSON: points and lines,
  box, violin, heat map, histograms, contour, bars, pie, and in 3D surface, points and mesh. Hover
  for a value, hide a series from the legend, zoom and pan from the chart's buttons.
- The library is loaded from the app's own files only for a document with a chart, the 3D part
  only for a 3D chart ([ADR-0010](docs/adr/0010-charts-plotly-partial-bundles.md)).
- Charts take the page's colours in both themes. Plotly's buttons that send a chart to its cloud
  are removed.
- On a touch screen a finger drag over a chart scrolls the page; a 3D chart turns after a tap.
- A chart is compared whole, picked for a comment on its lines, and exported as a picture.
- **`samples/13-charts.md`**: 13 charts and one broken on purpose.

### P4.30 Every kind of Mermaid diagram

- **Mind maps, architecture diagrams, the ELK layout and formulas inside a diagram** are drawn: the
  full Mermaid build is loaded from the app's own files for a document that has one of them, and the
  small build stays the one loaded for the rest.
- A diagram kind the small build does not know is tried with the full build before it is left as text.
- **`samples/12-mermaid.md`**: every kind the small build lacks and every kind new in Mermaid 12 (venn,
  ishikawa, tree view, wardley, cynefin, railroad grammars, use case, swimlane, event modeling, agent
  flow). `samples/03-diagrams.md` keeps one diagram broken on purpose instead of three.

### P4.29 Two inline layouts of a comparison

- **Inline, under the line**: each changed paragraph, list item, table row or line of code is the
  old one, then the new one right under it, each with its own changed words; unchanged parts once.
  **In the line** stays as before, and is the default.
- Chosen in the ⋮ of a comparison and in *Settings*; on the desktop in a *شكل المقارنة* menu in the
  viewer's bar; the export offers both inline layouts and side by side.

### P4.28 Open on GitHub where the user is

- **Open on GitHub opens what is open**: the folder, the file at its version and lines, a commit's
  page at the compared file, GitHub's comparison of two versions, a history's commits; not only the
  repository's page.
- On Android in the ⋮ of a folder, a file, a comparison and a history, a commit's long press and the
  changes' bar; on the desktop a button in the viewer's bar, **Ctrl+Shift+G**, and the right-click
  menus of files, folders and commits.

### P4.27 Back returns to where the page and the list were

- **Back finds a list where it was**: a folder, its search results, a file's history, a commit's
  changes, the issues and pull requests, the comments and the home screen, with the same row in view;
  Forward and another tab too, and after the app is closed and opened.
- **A file with formulas or diagrams returns to its place** after they are drawn, unless the user
  scrolls first.
- On the desktop the sidebar's files keep their position for each folder.

### P5.6 Packaging of the desktop app

- **The MSI** carries a Java runtime of the modules the app uses, installs for the user alone in
  `%LOCALAPPDATA%\Docs RTL Reader` without an administrator, apart from the data, and is attached to
  the release beside the APKs (`docs-rtl-reader-<version>.msi`, in `sha256sums.txt`) from the next version.
- **The embedded Chromium asks Google nothing at start**: Chrome policies (no browser sign-in, no default
  search engine, no AI mode, no connection ahead), and the accounts' request and Google's base address sent
  to reserved names that no server answers.
- The installer is signed in CI when a code-signing certificate is added as two secrets.

### P5.5 Keyboard and mouse on the desktop

- **Shortcuts for every action**, listed by F1: Ctrl+L, Ctrl+P, Ctrl+Shift+F, Ctrl+H, Ctrl+S, Ctrl+, and
  the font with Ctrl+=, Ctrl+- and Ctrl+0, beside F5, Ctrl+T, Ctrl+W, Ctrl+Tab and Alt+arrows; they work
  with the focus in the viewer too.
- **Right-click menus** on a link in the viewer, files, folders, repositories, tabs, commits, changed files
  and issues; Ctrl+click or a middle click opens a link in a new tab.
- **Panes resized by dragging** their edges; the widths and the window's size are kept.

### P5.4 Updates in the background on the desktop

- **Updates in the background on the desktop**: ⚙ → *التحديث في الخلفية*, every hour to every day;
  a Windows notification of what changed since each repository was last opened.
- With the check on, closing the window keeps the app **in the notification area**; its icon's menu
  opens the window, updates now, or quits.
- **What changed in the last update** is listed in the sidebar, each file opened as a comparison; a
  repository with news not yet opened is marked *جديد*.
- The app has its own icon for the window and the notification area.

### P5.3 GitHub on the desktop, second part: comments

- **Comments on the desktop**: *تعليق* in the viewer's bar, then a click on a paragraph or a line;
  the comment is written in a pane beside the viewer, with more elements, a chosen sentence, its type
  and a proposed text.
- Comments are **sent** alone, as an Issue, or all at once (one review per branch), and wait in a
  queue without a connection or an account.
- **GitHub's comments** are read after an update and a sign-in, drawn on their lines and replied to.
- A list of the comments in the sidebar, for every repository; a comment opens where it was written.
- The message bar can carry an action: *إرسال* after a save, *تراجع* after a delete.

### P5.3 GitHub on the desktop, first part

- **Sign in with GitHub on the desktop**: a button in the top bar; the short code is copied and
  GitHub opens in the browser. A personal access token works too.
- The token is kept **encrypted for the Windows account** (DPAPI).
- The account's repositories, **private ones included**, cloned with one click and updated with the
  account.
- The repository's **issues and pull requests** in the sidebar: open or closed, searched, each
  opened as a page in a tab, a reply written beside it, a pull request's changed files opened as
  comparisons.
- Fix (both apps): the state line of an issue page kept the order of its parts in a right-to-left
  line (`@name` was drawn as `name@`).

### P4.26 The repository on GitHub, its issues and pull requests, in the app

- At the root of a repository on GitHub, and in its ⋮: **Issues**, **Pull requests** and
  **GitHub** (the repository's page in the browser).
- The lists are in the app: open or closed, searched by words, 30 at a time with *Load more*,
  each row with its state, number, author, last update, comments and labels.
- An issue or a pull request opens as a page in the viewer, right to left when its text is: the
  description, then the conversation in order, with a review's verdict and a review comment's
  file and line. `#12` and links to the same repository's issues open their page in the app.
- A pull request's **changed files** open as comparisons, after its branch is fetched (also from a
  fork).
- **Reply** under the page, sent with the account.
- A public repository is read without signing in.

### P4.25 Moving between changes lands on the change itself

- The arrows of a comparison stop at **each changed word or sentence**, each added or removed
  sub-item and each group of changed code lines, not at the top of the whole block. The stop is
  centred and lit for a moment.
- After scrolling by hand, the next change is the first below the top of the view.
- **Dots beside the scrollbar**: one for each change, in its colour (added, removed, edited), the
  current one larger. A click on a dot goes to it.
- A counter between the arrows (`3/12`). On the desktop, F7 and Shift+F7.

### P4.24 No unchanged part shown twice in a comparison

- A changed list is compared **item by item at every depth**. A changed item's sub-items that did
  not change show once, and an added or removed sub-item is marked in its place. Before, an item
  with sub-items could make the whole list show twice, old then new.
- An item whose words went into bold (or out of it) shows its old text struck right above the new
  one, and its sub-items once.
- A changed **code block** is compared line by line: unchanged lines once, removed and added lines
  marked.
- A change inside a link's address no longer breaks the link in the comparison.

### P5.2 (fourth part) The desktop app: quick notes

- **Quick notes**: a phrase highlighted in the viewer gets a note from *ملاحظة على «…»* in the bar.
  The note is written in a pane beside the viewer, where more phrases can be added to it (they
  share its text and date), and it is saved with Ctrl+Enter. It stays on the computer, in
  `notes.json`.
- A note is drawn on its phrases with its state, and followed to other versions of the file. A
  click on it lists it with *Edit*, *Delete* and *Open its version*. The *Notes* menu chooses which
  notes a comparison draws and lists all the notes of the file.
- The window's menus and dialogs open above the viewer on Windows, where Chromium covered them.
- The bar over the viewer wraps to two rows when a pane narrows it, so the file's name stays.
- Reading the selected phrase, making a note and the list the viewer draws are in `core` for both
  apps.

### P5.2 (third part) The desktop app: the files tree, local files, export

- **The files tree**: a switch beside the folder's name shows every file of the branch instead of the
  folder's list, with the shown file's folders open, *Expand all* and *Collapse all*. It is kept
  after a restart.
- **Local files**: *Add local files…* copies files into the open folder, outside git, with the badge
  «محلي»; a name already taken gets a number. They are shown (with the repository's images),
  compared, and deleted after a question; they go with the repository.
- **Export a page** (⤓): the file or comparison shown is saved as one HTML page through the system's
  save dialog, inline or side by side, with the repository's details only when ticked.
- The export's request is built in `core` (`PageExport.request`) for both apps.
- Fix: a message between the page and the desktop app was cut at its first emoji, so a page with one
  could not be exported.

### P5.2 (second part) The desktop app: tabs, search, find in the file, settings

- **Tabs** in a strip over the viewer, each with its own back and forward: + or Ctrl+T opens the
  place shown in a new tab, × or Ctrl+W closes one, Ctrl+Tab and Ctrl+Shift+Tab step through them,
  and a click with Ctrl on a file or a result opens it in a new tab. They are kept after a restart.
- **Search** in the open folder: *Names* for files and folders, *Text* for the lines of the files,
  grouped by file with the line number and the match marked; with regex, whole word and match case.
- **Find in the file**: Ctrl+F (in the app or in the viewer) opens a bar with the count, the next
  and the previous (Enter, Shift+Enter) and the same options; Escape closes it. A hit of the text
  search opens its file at its line with its search running.
- **Settings** (⚙): theme, default direction, font size, wrapping of code, wide tables, and the
  layout and detail of a comparison. What is shown is drawn again at once.

## [0.3.1] - 2026-12-15

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.1.md](docs/releases/0.3.1.md). It carries P4.18 - P4.23,
built after 0.3.0, as a new version instead of publishing 0.3.0 again, at the owner's request.
P5.1 and P5.2 are the desktop app, built in the same repository but not part of the APK.

### P5.2 (first part) The desktop app: history and comparisons

- **The desktop app** has a bar over the viewer:
  - back and forward (Alt+← and Alt+→);
  - the title, and for a comparison what it is compared with, with its counts;
  - *Compare with another file…*, *Swap* and *Show the file*.
- **A file's history** opens in a pane beside the viewer. A commit opens its change compared with the
  one below it. *Show* opens that version, and *with the current* compares the open version with it.
- **Changed since you read it**: a bar over a file that changed since it was last read, with *Show
  the changes*.
- **Update** a repository with ↻ beside it, or F5. The file shown is drawn again from the new commit.
- `core` now builds the viewer's request for a location (`ViewerRequests`) and makes the history's
  choices (`FileHistory`). The Android app and the desktop call the same code.
- The smoke run of the desktop app also opens a comparison from the history. On Windows, CI fails if
  that comparison shows no change.

### Release: publishing a version again

- *Run workflow* of the release workflow has a **replace** input: at the owner's request, a
  version already published is checked (its tag must exist), built, and only then its release
  and tag are deleted and it is published again from the chosen commit. `tools/release-check.sh`
  takes `--replace` for the same check. Nothing runs it by itself.

### P4.23 One quick note on several phrases

- **Several phrases in one note**: while a note is written, highlight another phrase and tap *Add the
  selected phrase*; a phrase can be removed with its ×. The phrases share the note's text and date.
- **Shown together, lightly**: each phrase has its own 📝 with its order (`1/3`); a tap on one brings
  out all the phrases of its note, and the list shows them in order under one date.
- **For developers:** `NotePart`, `Note.more`, `Note.parts`, `Note.withParts`, `NotePlace.more`; the
  viewer takes `part` and `parts` for each phrase, `holdNoteSelection(key)`, `dropNoteSelection` and
  `focusNotes`, and reports the state of each phrase in `noteStates.parts`.

### P4.22 A changed table row shown old then new, not the whole table

- **A table row whose changed words went into bold** (or out of it) no longer turns the whole table
  into the old table and the new one. Inline, the old row is shown with its deleted words struck and
  the new one right under it with its added words marked; side by side, the row is marked in each
  table.
- **A row replaced entirely** shows the old row above and the new one under it (it was the other way).
- **A paragraph that changed with its formatting**, shown as the old one above the new one, now marks
  its deleted and added words.
- **For developers:** `markersToHtml(html, split)` splits a mark at a tag that crosses it;
  `renderTableDiff` shows such a row as a pair (`pair`).

### P4.21 Quick notes on highlighted phrases, followed across versions

- **Quick notes**, kept on the device and never sent: highlight a phrase with a finger inside a
  paragraph, an item, a cell or a line of code, then *Note*. Each phrase has its own note, marked
  green with a 📝; a tap shows it to edit or delete.
- **Followed after the file changes**: on another version a note stays on its phrase when its element
  is as it was, sits on the changed element when the phrase or a likeness is left (a dashed line or
  an outline), and becomes a small faded mark where it was when what it was on is gone. In a
  comparison a note on deleted text sits on that text.
- **Current, previous or both**: the ⋮ of a file or a comparison chooses the notes shown (kept), and
  *Notes on this file* lists them all with what each was written on and its version to open.
- **For developers:** `Note`, `NoteStore` (`notes.json`), `NoteTracking`, `NotePlacement` and
  `ViewSettings.noteFilter` in `core`; the viewer's `setNotes(notes, filter)`,
  `holdNoteSelection`, `releaseNoteSelection` and its `noteSelect`, `notes` and `noteStates`
  messages; `data-side` on the text cells of a code comparison side by side.

### P4.20 The files tree in every folder; the export's layout and the repository's details

- **Expand all** in the files tree beside a file, beside the button that folds all.
- **The files tree in any folder**, with no file open: *Show the files tree* in the ⋮ of the files
  screen; beside it on a tablet (the same setting as beside a file), over it on a phone. The folder
  open is marked; a long press gives the files screen's menus.
- **Export inline or side by side**: the export's dialog asks for a comparison's layout, the one
  shown chosen first; the screen does not change.
- **The repository's details are left out** of an exported page unless *Include the repository's
  details* is checked (kept): with them off, the header has the file's name and what changed, links
  to the repository's files keep their text with no address, and the file is `x (changes).html`.
- **For developers:** `SidePanelLayout`, `rememberFileTree` and `rememberTreeOpen` in the app;
  `layout` and `details` in the viewer's export request; `PageExport.fileName(…, details)`.

### P4.19 Forward; the files tree beside a file; a page exported to share

- **Forward** beside Back: an arrow in the bar once the tab has gone back, Alt+→ and the mouse's
  forward button (Alt+← and its back button go back).
- **The files tree beside an open file**, not only beside a comparison: *Show the files tree* in
  the ⋮. The repository's files at the open version, the open file marked, local files with their
  badge; a tap opens a file, a long press opens a menu. On a tablet it stays beside the viewer (kept);
  on a phone it slides over it, and so does the list of changed files of a comparison.
- **Export as an HTML page…** in the ⋮ of a file or a comparison, then *Share* or *Save to the
  device…*: one file that opens in any browser without the app, with the comparison's colours,
  deleted text struck, its layout (one column on a phone), formulas, diagrams, the repository's
  images inside it, folded code lines that open on a tap, and links to the repository's files on
  its platform. Comment marks and search marks are left out, and a policy in the page lets no
  script of the document run.
- **For developers:** `FileTree` and `PageExport` (with `PageChunks`) in `core`;
  `ViewSettings.treePanel`; the viewer's `exportPage(id, request)` and its `export` and
  `exportError` messages; a `FileProvider` for `cache/exports/`.

### P4.18 Comparing any two files; a long press opens a menu

- **Compare any two files** of a repository, not only two versions of one file:
  - from the tree or a search result: a long press -> *Compare with another file…*, then a tap
    on the other file (a bar says so; Back or *Cancel* stops);
  - from an open file: *Compare with…* -> *Compare with another file…*;
  - from a link in it: a long press on the link -> *Compare the open file with it*.
  The file started from is the new side; *Swap sides* in the ⋮. Either file can be at
  another version, or a local file added by hand.
- **A long press opens a menu** instead of a new tab, in the tree, the search results, the list
  of changes and on a link in the viewer. *Open in new tab* is one of its items.
- **For developers:** `FileCompare` and `CompareSide` in `core`; `Location.Diff.files`; a side
  at `~local` in a comparison.

Phase 5: the app on Windows desktop, built the way
[ADR-0009](docs/adr/0009-desktop-compose-and-jcef.md) decides.

### P5.1 The desktop app's walking skeleton

- A **desktop app** (`desktop/`, Compose for desktop, Arabic right to left).
  - Add a repository by its link, with the clone's progress, and remove it.
  - Browse the branch's folders, going up with ↑ or Alt+↑.
  - Open a file in **the same viewer** as the phone. Its `README.md` opens first.
  - Links to the repository's files open inside the app; links to other sites open in
    the browser.
- The viewer runs in an embedded Chromium. Its files and the repository's files are
  served by the app itself, from a reserved address that no server answers.
  Chromium's files ship inside the build.
- Data lives in `%LOCALAPPDATA%\DocsRtlReader` on Windows (`DOCS_READER_HOME`
  overrides it), with the same `state.json` and `repos/` layout as the phone.
- **For developers:**
  - `./gradlew :desktop:run` starts the app.
  - `./gradlew :desktop:smoke -Pargs="<repository> <file> [image]"` runs it on a file and
    reports what the viewer drew.
  - The `build` workflow has a `desktop` job on Windows: tests, the smoke check in both
    drawing modes, and an MSI installer.
- **Fixed before anyone met it:** Chromium 152 hung or exited on its first start with a
  new data folder. The switches the app now always passes fix it.
- **Requests to Google at start.** Chromium asked Google for updates, the network clock
  and a spelling dictionary, and the switches the app passes now stop these. It still
  asks for the profile's Google accounts and checks Chrome's AI mode. Chrome policies set
  by the installer are to stop those two (P5.6).

## [0.3.0] - 2026-12-14, phase 4: polish

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.3.0.md](docs/releases/0.3.0.md).

Built to the rules of [ADR-0007](docs/adr/0007-windows-desktop-is-a-target.md): the app is meant to
move to Windows desktop.

### P4.17 The layout in a comparison's ⋮, side by side over the whole width

- The ⋮ of a comparison offers **Comparison layout**: *Automatic*, *Inline* or *Side by side*, the
  same setting as in *Settings*, applied at once. The toggle between highlighted words and margin
  bars left the ⋮; it stays in *Settings*.
- **Fixed:** side by side, a file wrapped in raw HTML opened at its top and closed at its end
  (`<div dir="rtl">`, as in many READMEs and this repository's) showed every row squeezed into one
  half of the page. Both columns now fill the width, and what follows the wrapper keeps its direction.

### P4.5 Fixes carried to the VS Code extension

- No change in this app. The fixes of its comparison (tables row by row, lists item by item, a
  changed block paired with the most alike, a changed image description, heading ids as GitHub
  makes them) were carried to the side preview of the VS Code extension
  [markdown-rtl-diff](https://github.com/Ehab-Shweiki/markdown-rtl-diff), on its branch
  `claude/android-docs-review-app-o86ym0`.

### P4.13 Lists item by item, changed blocks paired by likeness

- A changed **list** is compared **item by item**, as a table is row by row: an item removed stays in
  its place struck through, an item added is marked, a changed item has only its changed words
  marked, and the items that did not change have no mark. A numbered list keeps its numbers, a
  checked task shows its new box. Side by side, each side shows its own items.
- A changed block is paired with **the block most like it** in the other version, not with the next
  changed block: a heading renamed after a removed section reads as renamed, and the section as
  removed.

### P4.16 Local files added by hand

- **Add local files…** in the ⋮ of a repository's folder: files picked from the device are copied
  into that folder on this device only, **outside git and its history**. A name taken by a file in
  git or another local file gets a number; nothing is overwritten.
- A local file shows with the badge **Local · no history**, in its folder and in the viewer, and
  opens with the viewer's features (its links and images reach the repository's files). It has no
  history, comparison or comments, stays through updates and branch changes, and is deleted from its
  row or its ⋮, or with the repository.
- *Storage location* shows the local files' folder, size and count.

### P4.15 Where a repository is kept

- **Storage location** in a repository's menu (on the home screen, and in the new ⋮ of its files):
  the folder's path on the device, copied with a button, its size and number of files, and what is in
  it (a bare git copy, shallow if so, in the app's private storage).
- *Switch branch* in the files screen moved into that ⋮.

### P4.14 Folders for the repositories

- **Folders on the home screen** for many repositories: *New folder* in the bar, then a repository's
  ⋮ -> *Move to folder…* (or a new folder typed in the same dialog). Repositories not in a folder stay
  on the home screen as before. Folders come first, in the order chosen for the repositories, each
  with its count and its changes not yet seen. A repository added from inside a folder goes into it.
- Renaming or removing a folder from its menu; removing it moves its repositories back to the home
  screen and deletes nothing.

### P4.1 Background updates

- **Update the repositories in the background** (Settings -> *Background updates*): every 1, 3, 6, 12
  or 24 hours, on Wi-Fi only if chosen. A repository updated by hand in the last half of the interval
  is not fetched again.
- **A notification of what changed since you last opened each repository**: one repository's opens its
  changed files, several open the home screen. Checks that come before you look add up into one
  update; the home card shows it in bold until the repository is opened. Android 13 asks to allow
  notifications; without them the repositories are still updated.

### P4.12 Sample documents

- **[`samples/`](samples/README.md)**: documents that try every part of the viewer at length (mixed
  directions, formulas, 20 kinds of diagram, tables, code, links and images, the search, a forced
  direction, a long file, a file to compare), with an Arabic index. The viewer check opens each one
  and fails on any error it does not say it has on purpose.
- A **very wide diagram scrolls sideways** instead of shrinking below half its size, so its text can
  still be read on a phone.
- A **broken diagram shows where it broke**: its line and a caret under the place, not only the first
  line of the message.
- An **English item in an Arabic list** (or the reverse) keeps its bullet inside the page.
- `samples/10-compare.md` has **two versions**, with every kind of change, to try the comparison; the
  viewer check compares them inline and side by side.

### P4.11 Find in the open file

- **Search inside the open file**: the magnifier in the top bar of a file (in a comparison, the menu ⋮),
  or Ctrl+F. Every match is marked, the current one in another colour, with *N of M*, ↑ and ↓ (Enter,
  Shift+Enter, F3), and the same options as the search in files. Arabic diacritics are ignored; a match
  may run across bold or a link. *File history* moved from the top bar to the menu ⋮.
- A result of **the search in files opens its file with that search already done**, at the match on its
  line. Going back finds the folder's search open as it was, with its text and mode.

### P4.10 Search options

- The search in the text of files has three options, as in code editors: **Regex** (`.*`, a regular
  expression), **Word** (`W`, a whole word only, in Arabic too) and **Case** (`Aa`, match letter case).
  Chips under the field turn them on and off; with a keyboard Alt+R, Alt+W and Alt+C. They are kept in
  the settings. Arabic diacritics are still ignored in every mode.
- An invalid expression shows why instead of results; a slow expression stops as soon as the text
  changes.

### P4.3 Formulas and diagrams

- **Formulas** in Markdown are drawn (KaTeX): `$...$` or `` $`...`$ `` inside a line, left to right
  inside an Arabic line too; `$$` on their own lines, `$$...$$` and a ` ```math ` block centered on their
  own lines. A price such as `$5 and $10` stays text.
- **Diagrams** in a ` ```mermaid ` block are drawn (Mermaid): flowcharts, sequence, class, state, Gantt
  and the other kinds, except mind maps and architecture diagrams; dark in the dark theme. A diagram
  that cannot be drawn keeps its text with a line saying why.
- Both come with the app (nothing from the network) and are loaded only when a document has one; the
  APK grows from about 2.9 MB to 4.1 MB.
- A formula or a diagram is picked for a comment on its source lines. In a comparison a changed inline
  formula is replaced whole, and a changed display formula or diagram is shown old and new, each drawn.

### P4.4 Side-by-side comparison

- On a wide page (840 px or more: a tablet held sideways, a desktop window) a comparison shows the **old
  version on one side and the new on the other**. Markdown block by block: unchanged blocks on both
  sides, a removed or an added block beside a hatched gap, in a changed block the removed words marked
  on the old side and the added ones on the new side, a changed table as two tables. Code line by line
  in four columns: a changed line and its new form in one row, long lines wrapped, unchanged runs folded
  as before. Turning the device or resizing the window switches the layout and keeps the place.
- A new setting, *Comparison layout*: **Automatic** (the default), **Inline** or **Side by side**.
- Comments are written on the new side only; the old side is not picked.

### P4.9 Fit wide tables to the screen

- A table wider than the screen is **fitted to its width**: long text wraps over more lines, the
  **longest columns are made narrower first** and a short column keeps its width; a long word (a path,
  an identifier) is broken only when the width cannot be reached otherwise. A new setting, *Wide
  tables*, chooses **Fit screen** (the default), **Screen ×** with a factor from 1.25 to 3 (1.5 makes
  the table one and a half screens wide, scrolling, with fewer broken words) or **Scroll** (as before).
  The padding of a fitted table is a little smaller.
- A **long press on a column header** (a right click with a mouse) opens width tools for that column:
  − and +, a handle to drag at its edge, *Auto* (the column follows the table again), *Reset table* and
  ✓; arrow keys work too. The other columns give way. The widths are **kept per file** (for the last
  200 files) and come back when the file is opened again. Header text is no longer selectable outside
  comment mode.

### P4.8 Search for text inside the files

- The search has a second mode, **Text in files**: a word or a sentence (two letters at least) is searched in
  the files under the open path, **at the open version** (an old commit too), ignoring letter case and
  **Arabic diacritics and elongation** (`الكتاب` finds `الْكِتَابُ`). Each result is the line with the match
  highlighted and `path:line` under it; a tap opens the file at that line, a long press in a background
  tab. Binary files are skipped, files over 1 MB are counted and not read, and only the first matches
  are shown (300 in all, 20 in a file) with a line saying so.

### P4.7 Copy the path up to a part

- A **long press on a part of the path bar** copies the path **up to that part**, without what follows
  (`docs/adr` from `docs / adr / x`), with no leading `/`; a long press on the repository's name
  copies the name. The last part, the open folder, now answers a long press too (it was a disabled
  button) and is shown bold. Before Android 13 a message shows what was copied; from 13 the system
  confirms by itself.

### P4.2 Search for a file or a folder by name

- A **magnifier** in a folder's bar opens a search over the names of the files and folders **under the
  open path**, at the open commit, and also in a **comparison**: a file that changed shows its colour
  and opens as a comparison, a file deleted since the base is struck through and opens its deleted
  comparison. Words are all required, in any letter case; a word with `/` is matched against the path.
  The best match comes first. Enter opens the first result and Escape closes the search. The file
  filter is respected, and a line says when it is on.

### P4.6 Sorting the repositories

- A **sort button** on the home screen (shown with two or more repositories) orders the list by
  *Date added*, *Last opened* or *Name*. Choosing the current one again reverses it; an arrow shows
  the direction. The choice is kept. *Date added*, oldest first, is the order the list always had, so
  nothing changes until it is chosen.
- A repository counts as opened when a tab shows one of its pages; one never opened sorts by the
  time it was added.

## [0.2.1] - 2026-12-10, phase 3: after the first runs on a phone

Published by the release workflow when the commit that raised `versionName` reached the
default branch. Notes: [docs/releases/0.2.1.md](docs/releases/0.2.1.md).

### P3.15 Taking back an element added to a comment

- In the panel of a **new comment**, each element added with *Add another element* has a **✕**
  that removes it, and when there are several the first one has it too. Until now an element
  added by mistake could only be dropped by cancelling the whole comment.
- While the app waits for another element, *Undo adding* beside the hint makes the last
  added element the one being picked again.
- Adding an element to a **saved** comment shows "Added to the comment" with *Undo*, which
  returns the comment to what it was (if it has not been edited since).

### P3.14 What the app wrote keeps its own look

- A comment written in the app and sent to GitHub (a review comment, a commit comment or an
  issue) is still drawn **as the app's comment** after it is read back: its mark has the colour
  of its type, the panel shows its type chip and where it went ("issue #N"), and there is no
  `@name`. The purple badge with `@name` is for what was **written on GitHub**, including by the
  same account, so the two can be told apart. Answers from others stay purple under it; the
  *Comments* line follows the last comment of the thread in the same way.

### P3.13 Issues that link a line, the pull request's conversation

- *Update* now also reads, from GitHub, **issues whose text links a line of a file** of the
  repository (the link the app writes into an issue, or one copied from github.com with *Copy
  permalink*), open or closed, with the comments under them. The issue is marked on its lines
  like any discussion: its **title**, who wrote it, its text, and the comments as replies. An
  issue with no link to a line is not read.
- *Update* also reads the **general comments of the branch's pull request** (its
  *Conversation* tab). A comment with a link to a line is drawn on that line; the others are
  listed in *Comments* as "pull request #N conversation" and open on GitHub.
- **Reply** works on both: a reply to an issue, or to a conversation comment, is posted as a
  new comment on that number (GitHub has no nested replies there).
- *Comments* says how many conversation comments and issues were read; a count that could not
  be read (for example Issues turned off in the repository) shows `؟`, and the review comments
  are still read.
- An issue the app sent is shown once, not as yours and again as GitHub's.
- Fixed: a comment on a **whole commit** (no file, no line) made the *Comments* screen fail
  when it built a line range of `0-0`.

### P3.12 Comparing commits, History options, a side list

- **Compare any two commits** from *History*: long-press a commit -> *Compare with another commit…*,
  then tap the other one in the same list. It opens the changed files between them with status,
  line counts and the list/tree switch (and, from there, the whole tree marked). The older one is
  the base whichever was picked first. When commits lie between them, the subtitle and the top of
  the title panel say how many.
- **Long-press menu** on every commit of *History*: compare with another commit, count changes
  from here, the commit's changes, its whole tree, view this version / compare with previous /
  compare with current (for a file), copy the commit id.
- **Cumulative counts**: under each commit, its own `+x −y` and below it `Σ +x −y` against a
  reference (the latest commit, or the one chosen with *Count changes from here*). The options
  button shows both (default), one of them, or neither, and the commit number.
- **Commit number on the branch** (`#128`, the oldest is 1) beside the id in *History* and in the
  title panel. Not shown in a shallow clone.
- **A side list of the changed files** beside a comparison on wide screens (a tablet; later
  Windows): a tree with A/M/D/R status, line counts and totals per folder, *Expand all* /
  *Collapse all*, hide and show. *Expand all* / *Collapse all* are also in the changed-files menu.
- The title panel closes by tapping its head, as well as by tapping outside, Back, or *Close*.

### P3.11 Commit tree, History counts, full titles

- In a commit's whole tree (*All files of this commit*), a file marked added, modified
  or renamed opens as a **comparison with the previous commit**. *View this version* in its
  menu opens it without the comparison. A file with no mark opens plainly.
- *History* (of the repository, a folder or a file) shows `+x −y` under each commit's
  message beside the author, the time and the commit id; for a file, its own counts. The
  same setting hides them.
- **Tapping a screen's title** shows it whole, with the repository, the path and, for a
  commit, its full id, message, author and date; the text can be copied.

## [0.2.0] - 2026-12-08, phase 3: review

Notes: [docs/releases/0.2.0.md](docs/releases/0.2.0.md).

### Releases from the Actions tab

- **Automatic**: a push to the default branch that changes `versionName` (and has no tag
  yet) builds, tags and publishes the release with its notes and APK, with no click.
  `tools/release-needed.sh` decides; a version that already has a tag is never replaced.

- *Actions* -> *release* -> *Run workflow* with a version publishes it: the tag, the
  release page with its **notes** ([docs/releases/](docs/releases/README.md): what is
  new, how to install, what was not tried), the APK and its checksum. Pushing a tag
  `v<version>` does the same.
- `tools/release-check.sh` refuses a version that does not equal `versionName`, a
  `versionCode` that did not go up, missing notes, and a tag that exists.
- `build.yml` only builds and tests now; it no longer attaches files on a tag.
- Version `0.2.0` (`versionCode` 2): published by the owner (tag `v0.2.0` on `4239d08`).

### P3.10 Comments in groups

- **Send all** puts the review comments of one branch and commit into **one review** on
  the pull request: one notification, one place on GitHub. If GitHub refuses the review
  (a line outside the diff), the comments are sent one by one as before. Commit comments,
  replies and issues cannot be grouped on GitHub; they are sent separately in the same action.
- **Several elements in one comment**: *Add another element* in the composer, then tap
  another paragraph. The first (in the file) is where the comment lives; the others are
  marked in the page too and listed in the sent text with a permalink each (an issue also
  quotes them). A saved comment can lose an element or gain one when edited.
- **A sentence inside an element**: select words with the finger and a chip offers to comment
  on those words only; the sent text quotes them.

### P3.9 Changed tables, row by row

- A changed **table** is one table: a row that did not change appears once and plain, a
  changed row appears once with **only the changed words** marked, a **deleted row stays
  where it was** (under the row before it, not at the end of the table, and not as a
  whole old table above the new one), an added row is tinted.
- A row replaced entirely shows the new row and the old one directly under it.
- The header is compared the same way. A different number of columns still shows the
  old table and the new one, as before.
- With *margin bars only* a changed row gets a bar and no words are marked.
- A deleted row cannot be picked for a comment; the other rows are picked on their own
  lines.

### P3.8 Commit view

- **Lines added and removed** (`+12 −3`) beside each file of a changed-files list, beside
  each folder of a tree, and on the home card next to "files changed in the last update".
  *Settings* -> *Show added and removed lines*, or the filter button, hides them.
- **The commit id** is in the subtitle of the file tree (`branch @ 1a2b3c4`).
- **Any commit as a whole tree**: in the changed files of a commit (from *History*), *All
  files of this commit* opens its complete tree; added, changed and deleted files are
  marked (colour, a word, their line counts), folders say how many files changed inside,
  and a deleted file is listed struck through in its folder and opens its old content.
  Files open as the version of that commit, and links between them stay on that commit.
- **Changed files as a list or as a tree** (the filter button): the tree holds only what
  changed, folders fold, with their totals.
- **A file filter**: all files, Markdown only, or a custom list (`md, txt, *.json`). It
  applies to every file tree and list of changes, and a folder with nothing to show is
  hidden. It is kept between screens and restarts.

### P3.7 Fixes after the owner's run

- **The repository card** no longer squeezes its text: a long branch name is cut with
  dots on one line, and "last updated" drops under it when the line is narrow.
- **Theme**: *Settings* -> *Theme* chooses System, Light or Dark. The documents, the
  screens and the icons of the status and navigation bars follow it.
- **The message bar** (for instance after sending an issue) is **swiped aside** to go.
- **Update from inside a file**: *More* -> *Update from the server* fetches the
  repository and draws the open file again, with a progress line, without leaving it.
- **Comments written on github.com on any commit are read** after an update, not only
  those on commits you commented on. A comment on a whole commit (no file) is listed in
  *Comments* and opens on GitHub. *Comments* also says what was read: the pull request
  number and its review comments, or that the branch has **no open pull request**, and
  how many commit comments.

### P3.6 Choose a repository from the account

- *Add repository* is now a **screen**: the link field as before, and under it **the
  repositories of your GitHub account**. A tap clones one; those already added say so.
- Signed out, the same screen offers the sign-in; **after a sign-in the app opens this
  screen**, so the next question is which repository.
- With a GitHub sign-in the list holds the repositories you gave the app, and *Choose
  repositories on GitHub* opens GitHub's page to add more; the list follows when you
  come back. With a pasted token it holds your repositories.
- A filter appears from seven repositories.
- **Cloning from a link is unchanged** (any git host). Branch and shallow clone moved
  behind *Branch and depth*.
- A private repository the app was not given now says so and offers the page to
  choose, instead of the general "check your sign-in".

### P3.5 Sign in with GitHub

- **Sign in with GitHub** in Settings: the app shows a short code, you type it on
  GitHub in your browser and approve, and the account appears in the app. The app
  never sees your password, and no token is copied by hand.
- The sign-in reaches only the repositories you install the GitHub App on, with three
  permissions (Contents read; Pull requests and Issues read and write).
- Its token lasts 8 hours and **renews itself**; a sign-in ended on GitHub (not used
  for six months, or the permission withdrawn) says so and asks for a new one.
- The pasted **access token still works**, behind *Use an access token instead*.
- This needs a GitHub App registered by the owner ([how](docs/github-app.md)); a build
  without its client id offers the access token only.
- Messages that named "the token" now say "your sign-in", for both ways.

### P3.4 Comments from GitHub, and replies

- **Update** now also brings what was said on GitHub: the review comments of the
  branch's open pull request, and the comments on commits. A message tells how many are
  new.
- They are drawn **on their paragraph or line**, with a purple badge. Tapping it shows
  the discussion: who wrote, when, the type when the text starts with one, the replies.
- A comment is followed to the version shown, like your own comments: it stays on its
  lines when text was added above it, and counts as "on an earlier version" when its
  lines changed.
- **Reply** under a discussion: text only, saved then sent like a comment, and it waits
  for the connection the same way. In a pull request it joins the discussion; on a
  commit it is a new comment on the same line (GitHub has no discussions there).
- The **Comments** screen lists the discussions of each repository under "On GitHub";
  a tap opens the file at their lines.
- The comments read from GitHub are kept on the device and shown without a connection.
- A comment you sent appears once: in its discussion in the file after the next update.

### P3.3 Send comments to GitHub

- **Send** a comment from the message that follows *Save*, from the comment's panel,
  or all at once from the **Comments** screen. Nothing is sent without a tap.
- The comment takes the form that fits where it was written:
  - on the latest version of a branch with an open pull request, on lines the pull
    request changed: a **review comment** on those lines; a *suggestion* becomes a
    block the author can apply;
  - on one commit (opened from a history), on lines that commit changed: a **comment
    on the commit**, under the line;
  - anything else, or *Send as an issue*: an **issue** with a permanent link to the
    lines and their text.
- The text starts with the type: `**question:**`, `**suggestion:**`...
- **Without a connection** the comment waits and goes out when the connection is back
  (while the app is open).
- When GitHub refuses, the reason is written under the comment with what to do: which
  permission the token lacks, issues turned off, repository not included in the token.
- The Comments screen is now the outbox: what waits, what was sent and where (with
  *Open on GitHub*), what was refused. The home badge counts what is not sent yet.
- Comments of a repository that is not on GitHub stay on the device, and say so.
- New permission: *view network connections*, to know when the connection is back.

### P3.2 Write a comment

- A round **Comment** button on every file and comparison: tap it, then tap a
  paragraph, a list item, a table row, a code block or a line of a code file. **+**
  and **-** widen and narrow the lines.
- Four types: note, question, suggestion, error. A *suggestion* has a second field
  with the source of the lines, to rewrite them.
- The comment is **kept on the device**, bound to
  the exact version of the file. Its block is tinted and carries a badge; tapping the
  badge lists the comments there, to edit or delete (with undo).
- After an update the comment **follows its lines**. When the lines themselves changed
  the file says so, and the comment opens on the version it was written on.
- A **Comments** screen, from the home screen's new icon: every comment not sent yet,
  by repository; tapping one opens the file at its lines.
- Deleting a repository says how many unsent comments go with it.
- Fixed: with the keyboard open, a screen's content left a bar-high gap above it.
- For developers: `tools/viewer-check.mjs` drives the built viewer page in headless
  Chromium ([docs/testing](docs/testing/README.md#viewer-check)).

### P3.1 GitHub account

- Settings has a **GitHub account** section: paste a personal access token, the app
  checks it with GitHub and shows the account; *Sign out* deletes the token.
  *Create a token* opens GitHub's page with the needed permissions filled in.
- **Private repositories** on GitHub clone and update with the token.
- The token is stored encrypted with a key held by the Android Keystore, is left out of
  backups, and is sent to GitHub only.
- Clear messages instead of an error text: sign in needed, token expired or revoked
  (the app signs out), token does not include this repository, repository not found,
  no connection.
- A GitHub address in SSH form (`git@github.com:owner/name.git`) is accepted and
  cloned over https.
- For developers: a fake GitHub server for tests and for the emulator
  ([docs/testing](docs/testing/README.md#fake-github)).

### Documentation

- The project's records: progress, an Arabic log of every commit, roadmap with steps,
  architecture, decision records, conventions, test strategy with a manual guide and a
  report per commit ([docs/](docs/README.md)).
- `tools/check-links.py` checks the links between the Markdown files;
  `tools/api-scan.py` lists references to APIs above the minimum Android version.

## [0.1.0] - 2026-12-06, phases 0 - 2: reader and compare

### Added

- Clone public git repositories (https or `git://`), full or shallow; update with a
  list of the files that changed; switch branches; open any commit.
- File tree with breadcrumbs; tabs, each with its own back and forward history, kept
  across restarts; long press opens in a new tab.
- Markdown rendered with a direction per block; file direction can be forced; Arabic
  comments in code blocks keep their order.
- Links between files: relative, absolute, headings (GitHub's rules, Arabic included),
  line ranges, and github.com links to the same repository; a message for a broken link.
- Compare: rendered Markdown diff with changed words marked; code diff with syntax
  highlighting, changed characters marked and unchanged parts folded; against the last
  version read, a branch or any commit of the file's history; arrows to move between changes.
- File history that follows renames; repository history with the files of each commit;
  "changed since you last read it".
- Code files with syntax highlighting; images.
- Arabic and English interface, dark mode, font size and line spacing.

### Fixed (found while testing on Android 9, before the first release)

- The git library called Java APIs that Android 8 - 12 do not have; they are redirected
  at build time.
- The viewer did not start on WebView 66.
- A changed image description showed broken markup in the diff.
- Mixed Arabic and Latin text in lists and subtitles was shown in the wrong order.
- The compare sheet stayed half open after its list loaded.
