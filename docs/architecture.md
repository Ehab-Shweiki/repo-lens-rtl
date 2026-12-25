[↑ docs](README.md) · [Root](../README.md)

# Architecture

> The parts of the app, what each one owns, and how they talk to each other.
> Why each choice was made: the [ADRs](adr/README.md).

## Parts

| Part | Language | Owns | Depends on | Tests |
| --- | --- | --- | --- | --- |
| [`web/`](../web) | TypeScript | The **viewer**: Markdown rendering with per-block RTL, rendered and code diffs, syntax highlighting, link resolution, picking blocks and lines for a comment and marking the commented ones, formulas, diagrams and charts. Bundled into one script the app ships as an asset; KaTeX and Mermaid are shipped beside it and loaded by the page only when a document has a formula or a diagram | markdown-it, diff, highlight.js, KaTeX, Mermaid (`@mermaid-js/tiny`) | `npm test` (Node) |
| [`core/`](../core) | Kotlin (JVM) | Everything that needs no Android: the git layer over JGit, the navigation model (locations, tabs, history), the saved state; the GitHub client; the sign-in with a GitHub App (device flow) and the session that renews its token; comments (model, store, following lines between versions, choosing the form and the text sent to GitHub, reading the comments on GitHub and placing them); quick notes (model, store, following an element's lines; `NotesSync`: syncing them through an encrypted secret gist, sharing a repository's notes by a link, and merging, [ADR-0015](adr/0015-notes-through-github.md)); the viewer's request for a location (`ViewerRequests`: the file or the two versions read from git, its kind, place and options; the platform gives its labels and origin) and the history's choices (`FileHistory`: a version, *with the previous*, *with the current*, *since last read*), so the app and the desktop decide alike | JGit, kotlinx.serialization | `./gradlew :core:test` |
| [`app/`](../app) | Kotlin (Android) | The screens (Jetpack Compose), one WebView per tab, the bridge to the viewer; the encrypted token store (a `TokenVault` of `core`) | `core`, the built `web` bundle | on a device |
| [`desktop/`](../desktop) | Kotlin (JVM, Compose for desktop) | The desktop app (phase 5, [ADR-0009](adr/0009-desktop-compose-and-jcef.md)): its window (`Main.kt`: a bar over the viewer, a file's history pane; `Panels.kt`: the tab strip, the search box and its results, the find bar, the settings dialog; `FilesPanels.kt`: the files tree, local rows, the export dialog; `NotesPanels.kt`: the quick notes' composer, list and menu; `GitHubPanels.kt`: the account window, the lists of issues and pull requests, a pull request's files, the bar over a page and the reply pane; `CommentPanels.kt`: the comment pane beside the viewer and the comments list in the sidebar), `DesktopModel` over `StateStore` and `RepoStorage` (a `Workspace` of tabs with back and forward, kept in the saved state; the history, two files compared, read marks, an update; a search of names or of text in the open folder; the files tree; local files; the export; quick notes; a `GitHubSession` over `DesktopVault`, with `DesktopGitHub` for the sign-in, the account's repositories, the issues and pull requests, a reply and a pull request's files; `DesktopComments` for the comments, kept in `comments.json` and `remote-comments.json`, sent and read through `core`; `DesktopBackground` for the check in the background and its notification), and `ChromiumViewer`, which runs the same viewer in an embedded Chromium (JCEF), serves it from an intercepted origin (`~local` from the local files) and drives its find and export; the data folder per system (`DesktopDirs`); a smoke mode that runs the real app on a file | `core`, the built `web` bundle (as resources), JCEF with Chromium's files of the build machine | JVM tests; `:desktop:smoke` runs the app (Xvfb on Linux, the `desktop` job on Windows) |
| [`buildSrc/`](../buildSrc) | Kotlin (Gradle) | A bytecode rewrite applied to JGit at build time ([ADR-0002](adr/0002-jgit-bare-clones.md)) | AGP instrumentation API | the API scan in the [test strategy](testing/README.md#api-level-scan) |

```mermaid
flowchart LR
  subgraph app [app - Android]
    UI[Compose screens] --> VM[AppViewModel]
    VM --> RM[RepoManager]
    VM --> TS[TokenStore<br/>Android Keystore]
    VM --> CS
    UI --> WV[ViewerWebView<br/>one per tab]
  end
  subgraph core [core - JVM]
    GR[GitRepo<br/>JGit, bare clones]
    MD[Model + StateStore]
    GH[GitHubApi]
    AU[GitHubAuth<br/>GitHubSession]
    CS[CommentStore<br/>CommentPlacement]
    SND[CommentSender]
    FET[CommentFetcher<br/>RemoteCommentStore]
  end
  subgraph web [web - viewer bundle]
    V[viewer.js<br/>render, diff, highlight, links]
    RL[katex.min.js, mermaid.tiny.js<br/>loaded on demand;<br/>mermaid.min.js for the diagrams<br/>only the full build draws;<br/>plotly-cartesian.min.js, plotly-gl3d.min.js<br/>for charts]
  end
  RM --> GR
  VM --> MD
  VM --> GH
  VM --> AU
  AU --> TS
  VM --> SND
  SND --> GH
  VM --> FET
  FET --> GH
  WV -- "open(request) / messages" --> V
  V -- "GET /repo/id/rev/path" --> WV
  V -. "a formula or a diagram" .-> RL
  WV --> GR
  GR -- "https, git" --> Remote[(git remote)]
  GH -- "https" --> API[(api.github.com)]
  AU -- "https" --> LOGIN[(github.com/login)]
```

## Rules for new code

Windows desktop is a target ([ADR-0007](adr/0007-windows-desktop-is-a-target.md)), so a
new step puts its logic in `core` (pure, tested on the JVM, no `android.*`), reaches
the phone's services through small interfaces, gives every touch action a mouse and
keyboard way, and keeps the viewer free of Android. A step's test report says in a
*Desktop* line what is in `core` and what is Android only.

## The links between the parts

| From -> to | Contract | Where |
| --- | --- | --- |
| app -> viewer | `window.viewer.open(request)` with an `OpenRequest` (kind, path, revisions, direction, style with `tableFit`, `tableFactor`, `diffLayout` (`auto`, `inline`, `split`) and `diffInline` (`line`, `under`: an inline comparison in the line or old then new under it) and `strike` (removed text struck through, or shown by its colour alone), built once by `ViewerRequests.style`, labels, `tableWidths`: the column widths the user fixed in the file's tables, `find`: a search to run once drawn, from a result of the search in files, `text`: the Markdown of a page the app wrote (an issue or a pull request), drawn instead of reading a file); also `gotoChange`, `setStyle`, `find(query, near, scroll)`, `findStep`, `findClear`, `exportPage(id, {head, statLabels})`; for comments `setCommentMode`, `extendSelection`, `setComments([{id, line, lineEnd, type}])` (type `remote` for a discussion read from GitHub); for quick notes `setNotes([{id, phrase, occurrence, context, line, lineEnd} or {…, from, to}], filter)`, `holdNoteSelection`, `releaseNoteSelection` | [main.ts](../web/src/viewer/main.ts), [ViewerRequests.kt](../app/src/main/java/io/github/ehabshweiki/repolens/web/ViewerRequests.kt) |
| viewer -> app | Messages over the bridge: `ready`, `rendered` (with the `layout` a comparison was drawn in; sent again when an automatic layout changes with the width), `error`, `link`, `scroll`, `brokenAnchor`, `tableWidths` (a table's column widths after the user changed them, kept by `TableWidths` in `core`), `found` (count, current, error of a search in the file), `findOpen` and `findClose` (Ctrl+F and Escape in the page), `export` (a part of an exported page: `id`, `index`, `count`, `data`) and `exportError`; `change` (the index of the change moved to by `gotoChange` and the number of changes); for comments `select` (the picked lines) and `comments` (the ids behind a tapped badge); for quick notes `noteSelect` (a highlighted phrase with its element), `notes` (the ids behind a tapped phrase or badge) and `noteStates` (what became of each note) | [ViewerWebView.kt](../app/src/main/java/io/github/ehabshweiki/repolens/web/ViewerWebView.kt) |
| viewer -> repository files | `GET https://appassets.androidplatform.net/repo/<repoId>/<rev>/<path>`, answered from git objects; a revision that is a commit id is cached for ever. The revision `~local` (a `~` is never in a git ref) answers from the repository's local files added by hand, and else from git at the branch tip, so a local document sees the repository's images | same |
| desktop -> viewer | The same as app -> viewer and viewer -> app. `window.Bridge.postMessage` is `bridge.js`, inserted into `viewer.html` when it is served, which forwards to JCEF's `window.cefQuery`. Text crosses JNI as modified UTF-8, which cuts a message at a character outside the basic plane, so `bridge.js` (from the page) and `ChromiumViewer.bmpOnly` (to it) write each half of such a pair as a JSON `\uXXXX` escape. Files come from `https://app.repolens.invalid` (reserved, so no server answers it; the app answers every request, though Chromium may look the name up first): `/assets/web/*` from the app's resources, `/repo/<repoId>/<rev>/<path>` from git; other pages open in the system browser | [ChromiumViewer.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/ChromiumViewer.kt), [bridge.js](../desktop/src/main/resources/desktop/bridge.js) |
| app -> git | `GitRepo`: clone, fetch, list, read, log, file history, changed files, a pull request's head (`fetchPull`: `refs/pull/<n>/head` and where it left its base). Read only: the app never commits or pushes | [GitRepo.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/GitRepo.kt) |
| app -> GitHub | `GitHubApi` over HTTPS with the user's token: the account (`/user`), and for comments the branch's open pull request, a review comment, a commit's patch, a commit comment, an issue; the review comments of a pull request, the comments of a commit, a reply; the repository's issues and pull requests (`items`, by `/search/issues` with words), one of them (`item`) and its conversation (`conversation`: comments, reviews, review comments). Without an account these lists and pages are asked for with no `Authorization` header (a public repository, at GitHub's lower rate). The token goes to `api.github.com`, and to `github.com` when git asks for it (`GitCredentials` answers for that host only) | [GitHubApi.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/GitHubApi.kt), [CommentSend.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/CommentSend.kt), [RemoteComments.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/RemoteComments.kt), [GitAuth.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/GitAuth.kt), [ADR-0004](adr/0004-github-token-auth.md) |
| app -> GitHub sign-in | `GitHubAuth` over HTTPS to `github.com/login`: ask for a device code, ask whether the user approved, refresh a token. It sends the public client id and no secret; `GitHubSession` keeps the current pair and renews it under a lock | [GitHubAuth.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/GitHubAuth.kt), [ADR-0006](adr/0006-github-app-sign-in.md) |
| app -> disk | `state.json`, one copy per process (`RepoLensApp.state`) that the screens and the background check both write to (repositories and their folders, tabs, read marks, settings, the accounts (site and login, never a token), the column widths fixed in tables, for the last 200 files), `repos/<dirName>/` (bare clones; the layout and the size on disk are `RepoStorage`), `local/<dirName>/` (files added by hand outside git, at their paths in the repository: `LocalFiles`), `accounts/<id>.bin` (each account's encrypted token, with its refresh token for a GitHub sign-in: [ADR-0013](adr/0013-accounts-on-several-sites.md); 0.3.3's `account.bin` becomes one at the first start: [ADR-0014](adr/0014-update-in-place.md)), `comments.json` (the user's comments and replies with their send state: queued, refused and why, sent and where), `remote-comments.json` (a copy of the comments read from GitHub, per repository), `notes.json` (quick notes; sent only encrypted, through notes on GitHub), `notes-sync.json` and `shared-notes.json` (the state of notes on GitHub, and what was last read from others' links), `notes-sync.bin` (the sync key, encrypted, excluded from backups) | [StateStore.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/StateStore.kt), [RepoStorage.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/RepoStorage.kt), [LocalFiles.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/LocalFiles.kt), [Comments.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/Comments.kt), [RemoteComments.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/RemoteComments.kt) |
| Android -> app (background) | JobScheduler job `1001` runs `UpdateJobService` every chosen interval on the chosen network, kept after a restart; it fetches the due repositories under the same per-repository lock as the *Update* button, writes `RepoLensApp.state` and posts one notification on the `updates` channel, whose tap starts `MainActivity` with the action `io.github.ehabshweiki.repolens.OPEN_UPDATES` and the repository's id (none for several). What to fetch, where a change starts and when to tell are `core` | [BackgroundUpdates.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/BackgroundUpdates.kt), [BackgroundUpdate.kt](../app/src/main/java/io/github/ehabshweiki/repolens/background/BackgroundUpdate.kt) |
| app -> TaskLens (Android) | With *Report reading time to TaskLens* on: `contentResolver.call("content://io.github.ehabshweiki.tasklens.activity", "report", <record>)`. The record is the activity record of TaskLens's contract, version 1: `{"v":1,"repository":"host/owner/name","start":<ms>,"end":<ms>,"tool":"reader","device":"phone-<model>"}`. The answer is a bundle with `result`: `failed` means send it again, any other word means do not. `ReadingTracker` decides what a stretch is, `ReadingReporter` what waits; the hand-over is a `ReadingSink`, so the desktop can report another way. The manifest declares the provider in `<queries>` | [ReadingTime.kt](../core/src/main/kotlin/io/github/ehabshweiki/repolens/core/ReadingTime.kt), [TaskLensLink.kt](../app/src/main/java/io/github/ehabshweiki/repolens/data/TaskLensLink.kt) |
| desktop -> TaskLens's data repository (GitHub) | With a repository named in Settings -> *General* -> *Reading time to TaskLens* (`ViewSettings.readingRepo`, `owner/name` on github.com): the records of this computer are appended to `activity/<device>-reader.jsonl` there, one activity record of TaskLens's contract on a line, device `pc-<computer name>`. `DataRepoSink` reads the file (`GET /repos/{r}/contents/{path}`, the blob when it is too large to come inline), appends the lines that are not in it and writes it back with the content name it read (`PUT`, commit message `activity: <device> reader`); a file changed in between (409) is read again once. Only this computer writes that file, and nothing in it is edited: a reading that goes on is a new line with the same start and a later end, and TaskLens counts the union. `DesktopReading` decides when the window counts as read (in front, a repository in the active tab, a move within five minutes), beats every ten minutes and writes what waits when the app closes. The account is a signed-in account on github.com, one with a token before one of the GitHub App, whose permission reads contents only ([github-app.md](github-app.md)). The channel is TaskLens's decision (its ADR-0005); a change of the file or the record is made there first |
| desktop -> app (background) | While the app runs, `DesktopBackground.run` checks a minute after the start, then every chosen interval, under the same per-repository lock as *Update* (`DesktopModel.fetchRecord`); with the check on, closing the window keeps the app in the notification area (Compose's `Tray`), whose notification or double click brings the window back on the last update's files | [DesktopBackground.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/DesktopBackground.kt), [Main.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/Main.kt) |
| desktop -> app (keys and mouse) | One table of shortcuts (`Shortcuts`) is read by the window's `onPreviewKeyEvent` and by Chromium's keyboard handler in `ChromiumViewer`, which catches the keys before the page when the viewer has the focus; a right click on a link in the page sends where it was, and the app opens its menu there (`LinkMenuPopup`); Chromium's own menu keeps only *نسخ*; the panes' widths and the window's size are kept in `layout.json` | [Shortcuts.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/Shortcuts.kt), [Mouse.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/Mouse.kt), [DesktopLayout.kt](../desktop/src/main/kotlin/io/github/ehabshweiki/repolens/desktop/DesktopLayout.kt) |
| desktop -> Chromium (policies) | At start, before `CefApp` is built, `ChromiumPolicies.install` writes three Chrome policies where `chrome_policy_id` points: the user's key `Software\RepoLensRTL\ChromiumPolicies` in Windows' registry, `chromium-policies/managed/` in the data folder elsewhere. `Chromium.SWITCHES` sends the accounts' request to `gaia.repolens.invalid` (`--gaia-url`) and Google's base address to `google.repolens.invalid` (`--google-base-url`; Windows ignores the search policy), and fails `*.repolens.invalid` inside Chromium (`--host-resolver-rules`). Neither reaches Chrome installed on the computer ([P5.6](testing/reports/2026-12-15-p5.6.md#google)) |

## Main flows

**Open a file.** A tab holds a list of locations like a browser's history. The screen
of a `File` location resolves the revision to a commit id, builds an `OpenRequest` and
hands it to the tab's WebView. The viewer fetches the file from the `/repo/` path,
renders it and reports `rendered` with the detected direction.

**Follow a link.** The viewer resolves the `href` against the current path
([paths.ts](../web/src/core/paths.ts)) and posts `link`. The app checks that the target
exists in that revision, then pushes a new location on the tab. A long press shows a menu
instead (`linkMenu`): open, open in a new tab, compare the open file with it, copy. Back pops it and restores the scroll position.

**Back to where it was.** Each `HistoryEntry` keeps the viewer's `scrollY` and its list's first row
shown and offset (`listIndex`, `listOffset`). The viewer posts `scroll`; a list's position is recorded
by `rememberEntryList` (Android) as it scrolls. Both are kept outside the state while they change and
written into the entry before the tab leaves it, and saved with the tabs. A list read in the
background is moved to its row once the rows arrive. The viewer scrolls to `scrollY` and again each
time the page grows (formulas and diagrams drawn after the text), until the user touches, scrolls or
presses a key (P4.27).

**Compare.** A `Diff` location names two revisions (and two paths, for renames, or for two
different files the user chose: `files`, built by `FileCompare` in `core`; either side can be a
local file, at `~local`). The
viewer fetches both sides and renders one document: Markdown as a rendered diff with
word marks, code as a unified diff with intra-line marks. Markdown blocks are matched
first; between unchanged blocks, a changed block is paired with the block of its kind in
the other version that shares the most words with it (`alignSteps` in
[diff.ts](../web/src/core/diff.ts)), a changed table is compared row by row and a changed
list item by item, at every depth: a changed item is merged block by block, a list inside it item by
item again (`mergeList`, `mergeBody`), and each line of the merged source keeps its line in the new
file. A changed code fence is compared line by line (`mergeFence`), and a link's address is one word
of the diff. The arrows of a comparison (`gotoChange`) stop at each detailed change the page shows:
a whole added or removed block, a marked word, a group of changed code lines, a changed block with no
marks; changes at one height are one stop (`stops.ts`, `changes.ts`). A strip beside the scrollbar
holds a dot for each of them. A changed row whose word marks would cross its formatting (words that went into
bold) is shown inline as the old row and the new one under it, each with its own words marked; on
one side only, a mark that crosses the edge of an element is split there (`markersToHtml(html, true)`). Side by side, each block is a cell of a row; the raw HTML of a cell, and of
a changed block inline, is balanced (`balanceHtml`), and a container left open is opened again in
the next cells of its side, so a `<div dir="rtl">` closed only at the end of a file does not
swallow the rows after it.

**Export a page.** *Export as an HTML page…* asks the viewer for `exportPage` with a header written
in the app's language (`PageExport.request` in `core`, with each app's words in `ExportLabels`: the repository, the two sides, what changed). The viewer
copies what it shows, drops the app's marks (comments, find, table handles) and anything that could
run (scripts, handlers, frames, forms), points links to the repository's files at its platform
(`webLink`), puts the repository's images and the KaTeX fonts the page was drawn with inside it as
data, and writes one document with `viewer.css`, its own policy and, for folded code, one script
allowed by its hash ([export.ts](../web/src/core/export.ts)). It posts the page in parts of 256 KB;
`PageChunks` joins them. The Android app shares the file from `cache/exports/` through a `FileProvider`, or
writes it where the system's picker says (the desktop saves it through the system's save dialog); `PageExport` names it. The request may ask for a
comparison's other `layout`: the viewer draws it in a hidden copy off the screen, at least 1000 px
wide for side by side, waits for its formulas and diagrams, exports the copy and removes it. With
`details: false` (the app's default) the header has no lines, and links to the repository's files
lose their address and title.

**The files tree beside a file.** `FileTree` in `core` turns the repository's paths at a version,
and the local files at the branch's tip, into rows: folders first, only the open ones expanded, the
folders of the open file opened. The files screen shows the same tree, its folder marked.
`SidePanelLayout` puts the panel beside the viewer or the files screen on a wide screen
(`ViewSettings.treePanel`, one setting for both) and over it on a phone.

**Sign in.** *Sign in with GitHub*: `GitHubAuth` asks GitHub for a short code, the
user types it on GitHub in the browser, and the app asks every few seconds until the
answer is a token (or "cancelled", or the code ran out). The other way: the user
pastes a token. Either way `GitHubApi.user()` checks it; then
the tokens are encrypted into `account.bin` and the login is kept in the state. Every
later request takes its token from `GitHubSession`, which renews a GitHub sign-in
before its eight hours end and once more if GitHub refuses it early. A clone
or an update of a `https://github.com/...` repository offers the token when the server
asks for it. When git is refused, the app asks GitHub whether the token itself is still
accepted, to tell "token expired" (it signs out) from "token does not include this
repository".

On the desktop the same session keeps its token in `DesktopVault` (`account.bin` beside
`state.json`), and the GitHub App's client id comes from `DesktopBuild`, written into the build from
`gradle.properties`. The window shows the short code with a button that copies it and opens GitHub's
device page; the device flow and the session are `core`'s.

**Add a repository.** The `AddRepo` location is one screen with two ways. A link to
any git host goes to `GitRepo.clone` as it always did. Under it, `GitHubApi.reachable`
lists the repositories of the account: for a GitHub sign-in the installations of the
GitHub App and their repositories, for a pasted token the repositories GitHub lists
for its owner. A tap clones the repository's `clone_url` with the session's token. The
list is not stored; it is read when the screen opens and after the user comes back
from GitHub's page for choosing repositories. A successful sign-in opens this screen.

**Issues and pull requests.** The `Issues` location (pull requests or issues, open or closed, the
words searched) lists a page of `GitHubItem`s; a choice replaces the location in the tab. The `Issue`
location reads the item and its conversation, and `ItemDocs.markdown` in `core` writes them as one
Markdown page in the app's words: the title (escaped), the state line, the description with `#12`
linked outside code, then the conversation ordered by time, a reply under the review comment it
answers, a review comment linked to its file at the pull request's last commit. The screen hands it
to the tab's viewer with `ViewerRequests.document` (`text`), so its links resolve like a file's at
the branch's tip; a link to the same repository's issue or pull request (`GitHubLinks.item`) becomes an
`Issue` location instead of the browser. *Files changed* fetches the pull request's head into the
bare clone (`fetchPull`), and opens the existing `Changes` location from where it left its base to
its head, as GitHub's *Files changed* does.

**Open on GitHub.** `GitHubLinks.at` turns the open location into its page on GitHub (P4.28): a
folder's `/tree/`, a file's `/blob/` with `#L` lines (and `?plain=1` for Markdown), a comparison of a
commit with its first parent the commit's page and otherwise a direct `/compare/a..b`, both at the
file's anchor (`#diff-` and the SHA-256 of its path), a history's `/commits/`. The tip is named by the
branch, a version by its commit; the parent is read from the local clone. Both apps call it.

**The repository's own site (P4.33).** `WebLinks.site` reads the site from the clone link (GitHub,
GitLab, Bitbucket, Gitea, Forgejo, Codeberg, or an unknown one named by its server) and the name its
button carries. `WebLinks.at` is the one mapping from a place to a page; each site gives its own links
(`SitePages`), GitHub's through `GitHubLinks` unchanged, and an unknown site its repository's page.
A copied path starts with the repository's name (`PathParts.withRepo`), in both apps.

The desktop draws the same pages: an `Issue` location is built by `DesktopRequests.document` from
`ItemDocs.markdown`, and the lists and a pull request's files are in the sidebar (Chromium is a
native window, so nothing can open over the viewer). A changed file opens as a `Diff` location from
`FileCompare.ofChange`, and why a list cannot be read is `ItemsProblem`, both in `core` for the two
apps.

**Comment.** Every rendered element carries the source lines it came from
(`data-line`, `data-line-end`). In comment mode a tap picks the innermost block (a
line, in code) and the viewer posts `select` with 1-based lines of the version shown.
The app reads those lines from git, trims blank edges and shows the composer **under**
the WebView, in the same window, so the text stays visible. A saved comment holds the
repository, path, **commit id**, lines, type, text and the quoted source
([ADR-0005](adr/0005-comment-targets.md)). After every render the app works out where
the file's comments sit on the commit shown (`CommentPlacement`: same commit, or
followed through a diff) and sends the marks to the viewer; those whose lines changed
are counted as outdated instead.

**Quick notes.** Outside comment mode (and while a note is written, to add a phrase to it) the viewer
watches the browser's selection: a phrase inside one
element is posted as `noteSelect` with the element's lines, the phrase as read (spaces run together),
which of its repeats it is, and the element's text. *Note* asks the viewer to keep the phrase marked
while the note is written. A `Note` keeps the commit, the lines, the phrase, its repeat and the
element's text, in `notes.json`; a note on several phrases keeps the others in `more` (`NotePart`),
with the same text and date, and each phrase is placed and drawn on its own (`part`, `parts`). After every render the app places the file's notes on the commit
shown (`NotePlacement`): the same lines if they did not change (`NoteTracking`, through a diff of the
two versions), otherwise the lines that took their place. The viewer looks for the phrase there
(`findNote` in [notes.ts](../web/src/core/notes.ts): without diacritics or tatweel, the repeat
noted, the element most alike), first in the text of the version shown, then in deleted text of a
comparison, then for an element still alike, then once in the whole file; what it finds is the
note's state (`same`, `changed`, `removed`, `gone`), sent back as `noteStates`. The filter (current:
`same`; previous: the others) only chooses what is drawn. Both apps read `noteSelect` with
`NoteSelection`, make a new note with `Note.create` and build the list for `setNotes` with
`NotePlacement.viewerList`, all in `core`. The desktop writes a note in a pane beside the viewer: on
Windows Chromium is drawn in a native window, so nothing is drawn over the page, and the window's
menus and dialogs are drawn on the window's own canvas. While one is open (`OpenPopups`, counted by
`AppDropdownMenu`, `AppAlertDialog` and the context menus) the viewer is replaced by a picture of
itself taken from the screen, and Chromium is hidden and moved out of the window
(`rememberFrozenViewer`): Compose clears the place of a Swing component after everything else is
drawn, so nothing drawn there could show while it stays. A popup as a window of its own
(`compose.layers.type=WINDOW`) was tried first; Compose 1.9 makes it a transparent window the size of
the app's window, which covered it on Windows (P5.10).

**Notes through GitHub** ([ADR-0015](adr/0015-notes-through-github.md), [notes-sync.md](notes-sync.md)).
`NotesSync` in `core` finds or creates the account's sync gist (`repolens-notes.json`), checks the key made
from the passphrase against it, opens each repository's file (`notes-<hash>.enc`, AES-256-GCM, the file's
name as associated data), merges it with the device's notes on the same `host/owner/name` (`NotesMerge`:
newer wins, the other body kept in its history, tombstones), and uploads only what changed, with the shares
and links in `links.enc`. `NotesSharing` writes one repository's notes to their own gist with a random key,
which is carried in the link after `#`, and reads others' links, with no token when no account serves their
host. `SharedNotesView` turns what was read into read-only notes (`Note.author`) for the same repository.
The app (`AppViewModel`) and the desktop (`DesktopNotesSync`) only keep the state files and the key, run
the sync on start and after changes, and draw the settings tab. On the JVM, `PATCH` goes through
`java.net.http` (`UrlConnectionTransport.fallback`).

**Send a comment.** *Send* marks the comment `queued` and starts the queue (`CommentQueue`, in
`core` for both apps; review comments on one branch and commit go as one review): one
comment at a time, `CommentSender` picks the form
([ADR-0005](adr/0005-comment-targets.md)) and calls `GitHubApi`. On success the comment
keeps where it went (form, link, number). A refusal that needs the user (a missing
permission, issues turned off) is stored with the comment and shown under it. No
connection, a server error or a rate limit leave it queued; the queue runs again when
`ConnectivityManager` reports a network, after a sign-in, and on the next *Send*. A
rejected token signs the account out. The desktop runs the same queue at start, after an
update and after a sign-in.

**Read the comments on GitHub.** After an update, `CommentFetcher` asks for the review
comments of the branch's open pull request; the comments of a commit are asked for when
that commit is shown. They are kept in `remote-comments.json` and grouped into
discussions (`RemoteThread`). After every render `RemotePlacement` works out where each
discussion sits on the commit shown, from the lines it was written on, with the same
following as the user's comments; the viewer draws them with their own badge colour.
A reply is a `Comment` with a `replyTo`: it goes through the same queue, and
`CommentSender` posts it to the discussion ([ADR-0005](adr/0005-comment-targets.md)).
`CommentRead` (in `core`) does the reading for both apps and merges it with what is kept,
and `CommentMarks` builds the viewer's list of marks, the user's and GitHub's. On the desktop a
comment is chosen by a click in the viewer's comment mode and written in a pane beside it,
since Chromium hides what is drawn over it.

**Update.** `fetch` moves the branch refs of the bare clone; nothing can conflict
because there is no working tree. The list of changed files between the old and the new
tip is kept so the user can open it later. The update then reads the comments on
GitHub (above).

## Security notes

- Markdown from a repository is untrusted. The viewer page has a Content Security
  Policy that forbids scripts other than the app's own files (the bundle, and KaTeX,
  Mermaid and Plotly shipped beside it), and the bridge accepts messages from the viewer's
  origin only. KaTeX runs with `trust` off and Mermaid with `securityLevel: 'strict'`, so a
  formula or a diagram cannot add links, HTML or scripts. A chart is JSON, never code; Plotly's
  buttons that would send it to Plotly's cloud are removed and its cloud options forced off
  ([ADR-0010](adr/0010-charts-plotly-partial-bundles.md)).
- An issue's or pull request's text is as untrusted as a repository's Markdown, and is drawn by
  the same viewer under the same policy; `ItemDocs` escapes the title and the author. Its images
  load from where they point, as a file's do (`img-src *`); a request made without an account
  carries no token.
- Reading time goes to the TaskLens app only when the user switched it on, and only to a provider in
  the package `io.github.ehabshweiki.tasklens`. It carries the repository's `host/owner/name` and two
  times; the user name and token of a clone link are cut off before. The package name is not proof of
  the app: TaskLens has no release signing key yet, so its certificate is not checked.
- Reading time from the desktop leaves the computer, to one place: the repository the user named in the
  settings, on github.com, with the token of an account already signed in. A line carries the read
  repository's `host/owner/name`, two times and the computer's name (`pc-<name>`, Latin letters and
  digits of the host name). Whoever can read that data repository reads which repositories were read
  and when, so it is meant to be private; the app does not check that it is.
- The token is encrypted with a key that never leaves the Android Keystore, is excluded
  from backups, and is sent only to GitHub's own hosts ([ADR-0004](adr/0004-github-token-auth.md)).
- On the desktop the token is kept by `DesktopVault`: on Windows encrypted with DPAPI
  (`CryptProtectData`) for the user's Windows account, with a fixed entropy, so another program
  of the same user cannot open it by a plain call; elsewhere (development and CI only) in a file
  only its owner can read. It is written to a temporary file and moved into place.
- *Sign in with GitHub* puts no secret in the app: the client id is public, the
  approval happens in the user's browser, the token lasts eight hours
  ([ADR-0006](adr/0006-github-app-sign-in.md)).
- The desktop's Chromium is started with switches that stop most of what Chrome asks
  Google at start ([report](testing/reports/2026-12-14-p5.1.md#google)). Since P5.6 the request for the
  profile's Google accounts, which no policy stopped, and the check of Chrome's AI mode, which a policy
  stopped on Linux but not on Windows, go to reserved names that no server answers, and a policy stops
  connections ahead
  ([report](testing/reports/2026-12-15-p5.6.md#google)).
- An exported page leaves the viewer's policy behind, so it carries its own: no script but the
  fold script, by its hash; no frame, form or base; styles and fonts from inside it; images from
  inside it or from the document's own links. Scripts, handlers and `javascript:` links are also
  removed from the copy ([report](testing/reports/2026-12-14-p4.19.md)).
- Notes leave the device only encrypted (AES-256-GCM): with a key from the sync passphrase (PBKDF2, 310,000
  iterations) to the user's own secret gist, or with a random key carried after `#` in a shared link, which
  browsers do not send. The passphrase is never stored; the derived key is kept by the Keystore or DPAPI and
  excluded from backups ([ADR-0015](adr/0015-notes-through-github.md)).
- A debug build can be pointed at the [fake GitHub](testing/README.md#fake-github); the
  code for that is in `app/src/debug` and is not part of a release build.
