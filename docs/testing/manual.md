[↑ Testing](README.md) · [Root](../../README.md)

# Manual tests

> What to do by hand, and what you should see. Each case has an id, the step that
> added it, and the last time it was run. A case run only on an emulator says so.

Setup for an emulator: [testing - on a device](README.md#on-a-device). On a phone use
any public repository URL instead of `git://10.0.2.2/sample.git`.

## Reader (phases 0 - 2)

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-01 | Share a repository URL from another app to the reader | The *Add repository* screen opens with the link filled in (in a new tab when another screen was open) | 2026-12-06, Android 9 emulator ✅ (again in P3.6, as MT-83) |
| MT-02 | Add a repository and tap *Clone* | Progress, then the file tree of the default branch | same ✅ |
| MT-03 | Open an Arabic `README.md` | Text right to left, images from the repository, inline code left to right, tables aligned to the right | same ✅ |
| MT-04 | Tap a relative link, a `/absolute` link, and a link to a heading in another file; press back after each | The target opens (scrolled to the heading); back returns to the same scroll position | same ✅ |
| MT-05 | Tap a link to a file that does not exist | A message "Not found in this version: path" | same ✅ |
| MT-06 | Long-press a link | A new tab opens in the background; the tab count goes up; the tab list shows both | same ✅ |
| MT-07 | Close the app and open it again | The same tabs and the same file | same ✅ |
| MT-08 | Push a commit to the remote, tap *Update* | A banner "N files changed in the last update"; tapping it lists the files; a new file opens as an all-green diff | same ✅ |
| MT-09 | Open a file, tap *Compare*, choose an older commit | A rendered diff: added, changed and removed blocks, changed words marked; the arrows jump between changes | same ✅ |
| MT-10 | Open a source file, compare it with an older commit | Line numbers of both sides, changed characters marked, unchanged lines folded ("N unchanged lines") | same ✅ |
| MT-11 | Set the device language to Arabic | Every screen mirrored; file names such as `.vscode` read correctly; commit rows keep the id in one piece | same ✅ |
| MT-12 | Clone a public repository **from GitHub over https** | As MT-02 | 2026-12-06, **the owner on a phone**: "it works excellently" (no detail given) ✅ |
| MT-13 | Use the app for a few minutes on a real phone: scroll long files, switch tabs, rotate | No stutter, no crash | same ✅ |

## GitHub account (P3.1)

On an emulator these cases use the debug build and the
[fake GitHub server](README.md#fake-github); on a phone, the real GitHub and a token
made as in [github-token.md](../github-token.md).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-14 | Settings: paste a wrong token, tap *Sign in* | A message under the field: GitHub did not accept this token. Leave Settings and come back: the message is gone | 2026-12-06, Android 9 emulator, fake GitHub ✅ |
| MT-15 | Paste a valid token, tap *Sign in* | The account's login and name replace the form; "Signed in as ..." | same ✅ |
| MT-16 | Signed out, add (or update) a private repository | "This repository is private or does not exist. Sign in ..." with a *Sign in* button that opens Settings | same ✅ |
| MT-17 | Signed in, add a private repository; push a commit to it and tap *Update* | It clones and opens; the update shows the changed file | same ✅ |
| MT-18 | Restart the device, open the app, update the private repository | Still signed in; the update works | same ✅ |
| MT-19 | Sign in with a token that does not include the repository, tap *Update* | "GitHub did not find this repository for your account ..." with a *GitHub account* button; still signed in | same ✅ |
| MT-20 | Revoke the token on GitHub, tap *Update* | "GitHub no longer accepts your token ..."; the app is signed out | same ✅ |
| MT-21 | Settings: *Sign out*, confirm | The form is back; the next update of a private repository asks for a sign-in; cloned repositories still open | same ✅ |
| MT-22 | With GitHub unreachable (network off), paste a token, tap *Sign in* | "No connection to the server." | same ✅ (server stopped; debug and R8 builds) |
| MT-23 | **With a real token**: sign in, clone one of your private repositories from GitHub, update it | As MT-15 and MT-17 | not run: no real token may be given to a session; **owner, on a phone** |
| MT-24 | Tap *Create a token* | The browser opens GitHub's new-token page with the name and the three permissions filled in | not run: no browser with internet on the emulator; **owner** |

## Comments (P3.2)

Writing comments and keeping them on the device. Any repository will do, signed in or
not. Sending them is the [next section](#sending-comments-p33).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-25 | Open a Markdown file, tap the round *Comment* button, then a paragraph | A bar says "Tap a paragraph or a line"; the paragraph gets a blue frame; a panel under the document shows "Line N" or "Lines N-M", the text of the lines, four types and a field. Links do not open while this mode is on | emulator, Android 9, Arabic ✅ |
| MT-26 | Tap **+**, then **-** | **+** adds the next block to the frame and to the line numbers; **-** takes it back | **+** ✅ on the emulator; **-** ✅ |
| MT-27 | Pick *Question*, write, tap *Save* | "Comment saved on this device"; the block is tinted and carries a badge in the type's colour; the keyboard never hides the *Save* button | ✅ |
| MT-28 | Close the app from the recent apps, open it again | The comment is still on its block | ✅ (debug and R8 builds) |
| MT-29 | Tap the badge | A panel lists the comments of that block: type, lines, "not sent yet", time. *Edit* opens the same form filled in; *Delete* removes it and offers *Undo*; *Send* is there for a GitHub repository | ✅ |
| MT-30 | Comment on a code block with the type *Suggestion* | A second field appears, filled with the source of the lines, ready to be changed | ✅ |
| MT-31 | Open a code file, tap the button, tap a line; tap an empty line | "Line N" with the line's text; an empty line is not picked; the page does not move sideways | ✅ |
| MT-32 | Open a comparison, tap the button, tap a changed paragraph | The lines are those of the **new** version and the quoted text is the new text | ✅ |
| MT-33 | In comment mode press the system *Back* | The mode ends; the file stays open | ✅ |
| MT-34 | Upstream, add lines **above** a commented paragraph; update the repository; open the file | The badge is on the same paragraph, now further down | ✅ |
| MT-35 | Upstream, **change** a commented paragraph; update; open the file | No badge on it; a bar says "Comments on an earlier version of this file: 1" with *Show* | ✅ |
| MT-36 | Home: tap the comments icon (its badge counts the comments not sent yet) | The comments of all repositories, newest first, each with type, text, file and lines. Tapping one opens the file at its lines: on the branch when the lines are unchanged, otherwise on the version it was written on | ✅ |
| MT-37 | Home: delete a repository that has comments | The question says its unsent comments will be deleted too; after confirming they are gone from the list | ✅ |
| MT-38 | Write a comment **in Arabic**, and one in the dark theme | Text reads right to left in the field, the panels and the list; colours stay readable | not run: `adb` cannot type Arabic and the emulator was kept in the light theme; **owner, on a phone** |

<a id="sending-comments-p33"></a>
## Sending comments (P3.3)

Signed in, with a repository **on GitHub**. On an emulator: the debug build pointed at
the [fake GitHub](README.md#fake-github) started with `--pull owner/name=<branch>:<base>`,
where the branch has commits the base does not. What the fake received is in its log.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-39 | Open a file on a branch that has an open pull request; comment on a paragraph the pull request changed; *Save*; tap *Send* on the message | "Sent: review comment on pull request #N" with *Open*. On GitHub the comment is on that line under *Files changed*, starting with the type (`**question:**`) | emulator against the fake ✅ (it received the commit, the path and the line) |
| MT-40 | The same on several lines with the type *Suggestion* and a changed text | On GitHub the comment covers those lines and has a suggestion block with *Commit suggestion* | emulator against the fake ✅ (it received `start_line` 15, `line` 17 and the suggestion block); how github.com shows it: **owner** |
| MT-41 | Comment on lines the pull request did **not** change (or on a branch without a pull request); *Send* | "Sent: issue #N". The issue's title is the first line of the comment; its text has the type, a link to the exact lines and the lines themselves (for a suggestion: a before/after diff) | ✅ |
| MT-42 | File history or repository log -> a commit -> *Compare with previous*; comment on a changed line; *Send* | "Sent: comment on the commit". On GitHub the comment sits under that line in the commit's diff | ✅ (the position in the diff was checked by hand) |
| MT-43 | Comments screen: ⋮ on a comment that would be a review comment -> *Send as an issue* | An issue is created; the pull request is not asked for | ✅ |
| MT-44 | Cut the connection (airplane mode; on the emulator stop the fake); write a comment, *Save*, *Send* | "No connection. Comments waiting: 1. They are sent when the connection is back."; the comment says "waiting to be sent" | ✅ |
| MT-45 | Bring the connection back, touch nothing | The waiting comment goes out by itself and a message says where it went | ✅ (the queue went out when the network came back; in that run GitHub then refused it, see MT-46) |
| MT-46 | Sign in with a token that lacks the *Issues* permission (fake: `--without <token>=issues`); send a comment that becomes an issue | "GitHub refused 1…"; under the comment, in red: "The token is not allowed to do this. GitHub asks for the permission: issues=write…". The comment is back to "not sent yet"; with a good token *Send all* sends it | ✅ |
| MT-47 | Comments screen: tap the *Send all* arrow in the top bar | Every unsent comment of a GitHub repository goes out; the count under the title drops; each sent comment says where it went. ⋮ -> *Open on GitHub* opens the browser at the comment | ✅ |
| MT-48 | Sign out; open the Comments screen; tap *Send all* | A bar and a message say "Sign in to GitHub to send comments" with *Sign in*; nothing is queued | ✅ |
| MT-49 | Look at the comments of a repository that is **not** on GitHub | "stays on this device", a line explaining why, and no *Send* in its menu | ✅ |
| MT-50 | Close the app and open it again | Sent comments still say where they went and still open on GitHub | ✅ (debug; and the R8 build installed over it) |
| MT-51 | Revoke the token on GitHub while a comment waits; tap *Send* | The app signs out and says the token is no longer accepted; the comment keeps waiting and goes out after the next sign-in | emulator against the fake ✅ (restarted with another token) |
| MT-52 | **Real GitHub, real token, on a phone**: send one review comment, one suggestion on two lines, one commit comment and one issue to a repository of yours, and look at each on github.com. Also: comment on the pull request's file, push another commit to the branch **without** updating in the app, then send | Each is on the right lines. The last one is accepted and GitHub shows it on the lines of the older commit (or as *outdated* if they changed) | not run: no real token may be given to a session; **owner** |

## Comments from GitHub, and replies (P3.4)

Signed in, with a repository on GitHub whose branch has an open pull request. On an
emulator: the fake GitHub with a **second user** (`--user` twice); what "someone else
writes on GitHub" is posted with that user's token through the same calls
([how](README.md#fake-github)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-53 | Someone else comments on a paragraph of the pull request on GitHub (one comment starting with `**question:**`, one on three lines). In the app tap *Update* | "New comments on GitHub in <repository>: 2" with *Show*. In the file each commented block is tinted and carries a **purple** badge | emulator against the fake ✅ |
| MT-54 | Tap a purple badge | A panel under the text: the lines and "review comment on pull request #N"; then who wrote, the type when the text starts with one, how long ago, the text without the prefix. *Open on GitHub* and *Reply* | ✅ |
| MT-55 | *Reply*, write, *Save*, then *Send* | The form says "Reply to @author", shows the comment being answered and has one field only. After *Save* the reply sits inside the discussion, "not sent yet". After *Send*: "Sent: review comment on pull request #N". On GitHub it is a reply in the same discussion, with no type prefix | emulator against the fake ✅ (it received `POST …/pulls/1/comments/1001/replies` with `{"body":"Links inside the repo"}`); the look on github.com: **owner** |
| MT-56 | *Update* again and open the discussion | The reply is in the discussion under your login, **once**: no second badge, no local copy beside it | ✅ |
| MT-57 | Someone comments on a line of a commit on GitHub. Open the file at that commit (or on the branch whose newest commit it is) | A purple badge on that line; the panel says "comment on the commit" | ✅ |
| MT-58 | Cut the connection; reply to that comment, *Save*, *Send*; bring the connection back and touch nothing | "No connection. Comments waiting: 1…", the reply says "waiting to be sent" and the discussions read from GitHub are still drawn. With the connection back the reply goes out by itself: "Sent: comment on the commit". When the commit is opened again, the comment and the reply are **one** discussion | ✅ (the fake received `{"body":"Will reword it","path":"docs/guide.md","position":7}`, the position of the commented line) |
| MT-59 | Close the app and open it again | The discussions are drawn again from the copy on the device, before anything is read from GitHub | ✅ (drawn without a connection: seen in MT-58) |
| MT-60 | Push a commit that rewords one commented paragraph and adds lines above another commented block; *Update*; open the file | The reworded paragraph has no badge, and a bar says "Comments on an earlier version of this file: 1" with *Show*. The other discussion moved with its lines; its panel shows the new line numbers | ✅ (lines 15-17 became 17-19) |
| MT-61 | Open the Comments screen (*Show* on that bar, or the home icon) | Under the repository, "On GitHub: N": each discussion with the last author, how long ago, the number of replies, the text, the file and lines. A tap opens the file at those lines; for the discussion whose lines changed, at the **version it was written on**, with its badge | ✅ |
| MT-62 | Sign in with a token that cannot read pull requests (fake: `--without <token>=pull_requests`); *Update* | A message says the comments were not read and names `pull_requests=read`, with *GitHub account*. The discussions read earlier stay | ✅ |
| MT-63 | In the panel: *Open on GitHub* under a discussion; *Edit* then *Delete* on a reply not sent yet | The browser opens at the last comment of the discussion. The form opens with the reply's text and "Reply to @author"; after *Delete* the discussion is as before, and *Undo* brings the reply back | ✅ (nothing reached the fake) |
| MT-64 | **Real GitHub, on a phone**: write a review comment on a line of a pull request on github.com and a comment on a line of a commit; *Update* in the app; reply to both from the app; look at github.com. Then push a commit that changes the commented line, and *Update* | Both comments on their lines in the app; both replies on github.com (the first inside the review discussion, the second as a new comment on the same line of the commit); after the push the first discussion is counted as "on an earlier version" | not run: no real token may be given to a session; **owner** |

## Sign in with GitHub (P3.5)

On an emulator: the debug build and the fake GitHub started with `--client fake-client`;
the user's part in the browser is played with `curl`
([how](README.md#fake-github)). On a phone: the real GitHub, after the owner has
registered the GitHub App ([how](../github-app.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-65 | Settings: *Sign in with GitHub*; *Copy the code and open GitHub*; approve on GitHub; come back | A code of eight letters. The browser opens GitHub's page for the code. Back in the app the account appears by itself within a few seconds, with "the sign-in renews itself" | 2026-12-06, Android 9 emulator, fake GitHub ✅ |
| MT-66 | Start a sign-in and cancel it **on GitHub** | "The request was cancelled on GitHub. Nothing was changed." | same ✅ |
| MT-67 | Start a sign-in and tap *Cancel* in the app | The sign-in button is back; the app stops asking GitHub | same ✅ |
| MT-68 | Signed in this way, add a private repository the GitHub App was given (fake: `--installed octo=team/handbook`) | It clones and opens | same ✅ |
| MT-69 | Eight hours later (fake: `POST /_fake/expire?login=octo`), tap *Update* | The update works and nothing is said about the sign-in: the app renewed the token | same ✅ |
| MT-70 | Close the app and open it again | Still signed in; no token is stored in the clear | same ✅ |
| MT-71 | Withdraw the permission on GitHub (Settings -> Applications -> Authorized GitHub Apps; fake: restart it or `POST /_fake/revoke?login=octo`), then *Update* or add a private repository | "Your GitHub sign-in has ended ..." with *Sign in*; the account is signed out; the cloned repositories stay readable | same ✅ |
| MT-72 | Signed out: *Use an access token instead* | The token form of MT-14, with a link back to *Sign in with GitHub*; a pasted token signs in | same ✅ |
| MT-73 | A build whose client id GitHub does not know (fake: start it without `--client`) | A message under the button: GitHub does not accept this sign-in from this build, use an access token instead, and GitHub's answer | same ✅ (seen again with its final wording in P3.6) |
| MT-74 | Arabic interface: the code and the sentences around it | The code reads left to right; punctuation stays at the end of each sentence | same ✅ |
| MT-75 | **Real GitHub, on a phone**, after the GitHub App is registered and its client id is in the build: sign in with the code; install the GitHub App on one private repository; clone it; comment and reply; use the app again the next day (the token has been renewed by then); withdraw the permission on GitHub and tap *Update* | Each step as in MT-65 to MT-71, and the approval page on GitHub names the GitHub App and lists Contents, Pull requests and Issues | not run: the GitHub App is not registered yet; **owner** |

## Choose a repository from the account (P3.6)

On an emulator: the debug build and the fake GitHub started with `--client fake-client`
and `--installed octo=<repositories>`; what the user does on GitHub's page is played
with `curl` on `/_fake/install` ([how](README.md#fake-github)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-76 | First start, no repository; tap *Add repository* | The home screen says to add one from the GitHub account or with a link. A **screen** opens: the link field with *Clone* and *Branch and depth*, then "From your GitHub account" with the sign-in | 2026-12-06, Android 9 emulator, Arabic, fake GitHub ✅ |
| MT-77 | On that screen, *Sign in with GitHub* and approve | The code is shown in the same screen. After the approval the repositories the app was given are listed there, the most recently pushed first, a lock on the private ones, the description under the name, and *Choose repositories on GitHub* under the list | same ✅ |
| MT-78 | Tap a repository of the list | The home screen shows the clone's progress, then the repository opens | same ✅ |
| MT-79 | Open *Add repository* again | That repository says "Added"; tapping it opens it | same ✅ |
| MT-80 | *Choose repositories on GitHub*; add repositories there; come back to the app | The browser opens the GitHub App's page. Back in the app the list is read again by itself and shows the new repositories | same ✅ (the fake's page; the choice made with `curl`) |
| MT-81 | With seven repositories or more, type in *Filter* | The section moves up so the results stay above the keyboard; only the matching names stay; a name that starts with a dot reads correctly in Arabic | same ✅ (the "no repository matches" sentence was not seen) |
| MT-82 | Type a link to another git host (`git://...`) and tap *Clone* | It clones and opens, as before P3.6 | same ✅ (*Branch and depth* was not opened in the final build) |
| MT-83 | Share a repository link from another app | *Add repository* opens with the link filled in, in a new tab when another screen was open | same ✅ |
| MT-84 | Signed in with GitHub, clone by link a private repository the app was not given | A message: GitHub did not find it for your account, check the address or add it to the repositories this app may see, with *Choose repositories* | same ✅ (the action was not tapped) |
| MT-85 | Take every repository away from the app on GitHub (fake: `/_fake/install` with an empty `repos`), then *Reload* | "This app has not been given any repository on GitHub yet..." and the button to choose | same ✅ |
| MT-86 | No connection to GitHub, *Reload* | "No connection to the server" in the section with *Try again*; the link field stays usable | same ✅ |
| MT-87 | The permission withdrawn on GitHub (fake restarted), *Try again* | The account signs out with the "your sign-in has ended" message, and the section shows the sign-in again | same ✅ |
| MT-88 | Sign in with a pasted token in Settings | The app goes to *Add repository*; the list holds what GitHub lists for the token's owner; there is no *Choose repositories on GitHub* | same ✅ |
| MT-89 | **Real GitHub, on a phone** (with MT-75): after the sign-in the list shows the repositories the GitHub App is installed on; *Choose repositories on GitHub* opens GitHub's page for the app and the list follows the choice; with a pasted token the list shows your repositories | As MT-77, MT-80 and MT-88 | not run: needs the owner's GitHub App |

## Fixes after the owner's run (P3.7)

On an emulator or a phone: the debug build and the fake GitHub with a pull request
(`--pull team/handbook=<branch>:main`). **Not run yet**: the session that built P3.7 had no
emulator (no hardware acceleration), so only the JVM tests, the viewer check and the
build ran ([report](reports/2026-12-07-p3.7.md)). Run these before the next release.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-90 | Clone a repository whose branch is long (`claude/android-docs-review-app-o86ym0`), look at the home screen in a narrow window and in the dark theme | The card keeps the branch on one line, cut with dots; "last updated" is on one line, under the chip when there is no room; no text runs down letter by letter | not run |
| MT-91 | *Settings* -> *Theme*: Dark, then Light, then System; open a Markdown file each time | The screens and the document change at once and stay after a restart; with Dark on a phone set to light (and the reverse) the document and the status bar follow the choice, not the phone | not run |
| MT-92 | Send an issue (the message bar appears), swipe the bar to either side | It goes away at once; another message that follows is shown normally | not run |
| MT-93 | In a file, push a commit to the repository on the server that changes it, then *More* -> *Update from the server* | A progress line shows, then the file draws again with the change; the screen did not change; the menu item is off while updating | not run |
| MT-94 | On github.com (fake: `POST` a commit comment by another user) write a comment on a commit you never commented on, then update | The *Comments* screen lists it (and shows it on its line in the file); the line under the repository name says how many commit comments were read | not run |
| MT-95 | A comment on a whole commit (no file) | Listed as "Whole commit <sha>"; a tap opens it on GitHub | not run |
| MT-96 | Switch to a branch without an open pull request, then update; open *Comments* | The line says there is no open pull request for that branch, with the commit comments count | not run |

## Commit view (P3.8)

On an emulator or a phone, with a repository that has several commits (one that adds a
file, changes one, deletes one, and a folder with only Markdown). **Not run yet**: no
emulator in the session that built it ([report](reports/2026-12-07-p3.8.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-97 | Update a repository that has new commits | The home card says "N files changed in the last update" with `+x −y` in green and red; with *Show added and removed lines* off in Settings it is gone; an update recorded by an older build shows no counts | not run |
| MT-98 | Open the repository: the subtitle | `branch @ <7 characters>`: the commit the branch is at | not run |
| MT-99 | *History* -> tap a commit | Changed files with a `+x −y` beside each (a picture has none), and above them the number of files and the totals | not run |
| MT-100 | There, *All files of this commit* | The whole tree of that commit, subtitle `@<sha>`, "Changes against <parent>" and the totals; added files green with "added", changed ones blue with "modified"; folders say "N files changed here" with their totals | not run |
| MT-101 | In that tree open a folder holding a deleted file; tap the deleted file | The deleted file is listed struck through, in red, with its counts; tapping it opens the comparison with its old content. A folder deleted whole is listed too and opens as the earlier commit | not run |
| MT-102 | Open a changed file and follow a link to another file | It shows that commit's version; the link opens that commit's version of the other file | not run |
| MT-103 | In the changed files, filter button -> *Show as a tree* | Only the changed files, in folders with their totals; tapping a folder folds it; the choice stays after leaving the screen | not run |
| MT-104 | Filter button -> *Markdown files only*, in the list and in the full tree | Only Markdown files; a folder with none is gone; "showing 3 of 7" over the list; with nothing left the screen says no file matches | not run |
| MT-105 | Filter button -> *Custom…*, type `txt, *.json` | Only those; the menu shows the list beside *Custom…*; an empty list shows everything | not run |

## Changed tables (P3.9)

On an emulator or a phone, with a file whose table changes between two commits (a cell
edited, a row deleted in the middle, a row added, a header renamed). The browser check
([viewer check](README.md#viewer-check)) already draws one case in headless Chromium; the
WebView of an old phone is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-106 | Compare two versions of a file where one cell of a table changed | One table. Only that cell has marks: the old words struck on red, the new on green. The other rows are plain | not run |
| MT-107 | A row deleted in the middle of the table | The row stays in its place, red and struck, under the row before it; the table does not end with it | not run |
| MT-108 | A row added; a row replaced by a different one | The added row is green; the replaced one shows green, with the old row directly under it | not run |
| MT-109 | *Settings* -> margin bars only, the same comparison | A bar on the changed row, no marked words | not run |
| MT-110 | Comment mode in that comparison: tap the deleted row, then another row | Nothing is picked on the deleted row; the other row is picked on its own line | not run |
| MT-111 | The same comparison in the dark theme and with the Arabic interface | Marks readable; the bars are at the start side of the table | not run |

## Comments in groups (P3.10)

On an emulator or a phone with a signed-in account, a repository whose branch has an open
pull request, and a file with several paragraphs. The group review is checked against the
fake GitHub in the JVM tests; the real GitHub and these screens are **not run**
([report](reports/2026-12-07-p3.10.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-112 | Comment mode: tap a paragraph, *Add another element*, tap a second paragraph further down, tap a third | Both marked in the page; the panel lists the later ones as "Also on: lines N" with their text; the hint says to tap another element while waiting | not run |
| MT-113 | Tap an element already chosen for this comment (no pending add) | It leaves the comment; the page drops its mark | not run |
| MT-114 | Save a comment with three elements, then tap each of the three marks | Each opens the same comment; its card says "+2 more elements" | not run |
| MT-115 | Select a few words inside a chosen paragraph with the finger | A chip *Comment on the selected sentence only* appears; tap it and it shows the words in «»; tap it again and the comment is on the whole element | not run |
| MT-116 | Edit a saved comment: remove one of its elements; then *Add another element* and tap a new paragraph, *Add to the comment* | The element is gone; the new one is listed; the comment (and its draft text) is kept | not run |
| MT-117 | Send a comment with several elements and a sentence (as a review comment, then as a commit comment, then as an issue) | The body has the quoted sentence in a `>` block and "Also on:" with a permalink per element; an issue also quotes each element | not run |
| MT-118 | Write three comments on a branch with an open pull request, then *Send all* | One message: "3 comments sent as one review on pull request N"; on GitHub one review with three comments and one notification | not run |
| MT-119 | *Send all* with a mix: two review comments, one reply, one comment made as an issue | The two review comments go as one review; the reply and the issue are sent on their own in the same action | not run |
| MT-120 | *Send all* when one of the lines is no longer in the pull request's diff | The group is refused whole by GitHub; the comments are then sent one by one and the one that cannot be placed keeps its refusal | not run |

## Opening from a commit, counts in History, full titles (P3.11)

On a phone or emulator with a repository that has a few commits (one changing a file, one
adding, one deleting, one renaming). The core part (the counts) is a JVM test; the screens
are **not run** ([report](reports/2026-12-09-p3.11.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-121 | *History* -> a commit -> *All files of this commit* -> tap a file marked *modified* | The file opens as a **comparison with the previous commit** ("Compared with <sha>"), with the changes marked | not run |
| MT-122 | There, tap a file marked *added*; a file that was renamed; a file with no mark | The added one shows all as added; the renamed one is compared with its old name; the unmarked one opens plainly, with no comparison | not run |
| MT-123 | In that comparison: menu -> *View this version* | The file of that commit opens with no comparison; back returns to the comparison | not run |
| MT-124 | *History* of the repository and of one file | Under each commit's message, beside the author, time and id: `+x −y` (the file's own counts in a file's history, the commit's totals in the repository's); none for a picture; hidden when *Show added and removed lines* is off | not run |
| MT-125 | Scroll a long history quickly | The counts appear as rows come into view; the list stays smooth | not run |
| MT-126 | Tap the title of a file, a folder, a commit's changes, a history | A dialog with the title, the subtitle in full, the repository, the path, and for a commit its full id, message, author and date; the text can be selected and copied | not run |
| MT-127 | The same on a narrow phone with a long file name and a long commit message, in Arabic and English | Nothing is cut in the dialog; it scrolls if long | not run |

## Comparing commits, History options, the side list (P3.12)

On a phone and on a wide screen (a tablet, or an emulator at 1280x800), with a repository of at
least six commits that changed several files in several folders. The core part (commits between,
cumulative counts, commit numbers) is a JVM test; the screens are **not run**
([report](reports/2026-12-10-p3.12.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-128 | *History* of the repository -> long-press a commit -> *Compare with another commit…* | A banner "Choose the other commit to compare with <sha>" with *Cancel*; the first commit is tinted; Back also cancels | not run |
| MT-129 | Tap another commit, older or newer | *Compare commits* opens: the changed files between them (older as the base whichever was picked first), with status, `+x −y` and the list/tree switch; the subtitle says "N commits between" when N > 0 and nothing when they are neighbours | not run |
| MT-130 | There, tap the title | A panel with the commits-between count **first**, then the repository, "Compared with" (the older commit), the newer commit's id, its number on the branch, message, author, date | not run |
| MT-131 | Tap the head of that panel (its title row) | It closes. It also closes by tapping outside, Back, or *Close* | not run |
| MT-132 | In that comparison: *All files of this commit, with what changed marked* | The whole tree of the newer commit, marked against the older one | not run |
| MT-133 | Changed files as a tree -> menu -> *Expand all*, then *Collapse all* | Every folder opens, then every folder folds | not run |
| MT-134 | *History* of the repository: look at a row | Under the message: author, time, id and the commit number (`a1b2c3d #128`) on one line with `+x −y` at the end; below it `Σ +x −y` (cumulative against the latest commit). The newest row has no Σ line | not run |
| MT-135 | Options button -> *Each commit only*, then *Cumulative only*, then back to *Each commit and cumulative* | One line of counts, then only the Σ line, then both; the choice stays after leaving the screen; *Commit number on the branch* off removes `#n` | not run |
| MT-136 | Long-press a commit -> *Count changes from here (cumulative)* | That row is tagged *reference*; every other row's Σ is against it (older and newer rows alike); options -> *Cumulative counts against the latest commit* returns to the default | not run |
| MT-137 | *History* of one file: the same, and tap a row | The counts are of that file; a tap opens the menu; the menu of a long press is the same, with *Compare with another commit…* and *Copy commit id* | not run |
| MT-138 | A shallow clone (depth 50): *History* | No `#n` (the count would start at the shallow edge); counts as usual | not run |
| MT-139 | On a wide screen open a changed file from a comparison | A side list of the changed files as a tree: A/M/D/R letters, `+x −y`, folders with totals; the open file is highlighted; a tap opens another file's comparison in place; *Expand all* / *Collapse all* work | not run |
| MT-140 | Hide the list with its ✕, then show it from the viewer's menu; try on a phone | Hidden and shown, and kept after leaving; on a phone width there is no list and no menu item | not run |
| MT-141 | The title panel of a commit | Its number on the branch ("#128 of 140") sits between the id and the message | not run |

## Issues that link a line, the pull request's conversation (P3.13)

With a repository on github.com that has an open pull request for the branch shown in the
app, and the app signed in. The core part (reading, anchoring, the replies, the refusals) is a
JVM test against the fake GitHub; the screens and the real GitHub are **not run**
([report](reports/2026-12-10-p3.13.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-142 | On github.com open a file at a line, *Copy permalink*, and write a new issue whose text holds that link. In the app, *Update* the repository | The message "New comments on GitHub in <repo>: 1"; *Comments* says "Issues that link a line: 1" under the repository, and lists the issue under *On GitHub* with its **title**, the file and line, and "issue #N" | not run |
| MT-143 | Tap that entry, then tap the purple mark on the line | The file opens on those lines; the panel shows the issue's title, who wrote it and when, its text, and the comments under it as replies. A closed issue says "closed" | not run |
| MT-144 | In the app write a comment, send it as an issue (*Send as an issue*), then *Update* | The comment is shown once, not once as yours and again as GitHub's; a comment another person adds to that issue shows as its reply after the next update | not run |
| MT-145 | Under an issue's discussion tap *Reply*, write, save, send | The text is a comment on the issue on github.com, under it; after an update it is in the discussion and not twice | not run |
| MT-146 | On the pull request's *Conversation* tab (not on a line) write a comment. *Update* | *Comments* says how many conversation comments were read; the comment is listed under *On GitHub* as "pull request #N conversation"; a tap opens it on GitHub | not run |
| MT-147 | Write a conversation comment that holds a permalink to a line, *Update*, open that file; then *Reply* under it | The comment is marked on that line (the others are not); the reply is a **new comment** in the conversation (GitHub has no replies there) | not run |
| MT-148 | An issue with no link, one whose link has no line (`.../blob/main/file.md`), and one linking a file of another repository | None of the three is listed or counted | not run |
| MT-149 | A repository with Issues turned off in its settings: *Update* | The review comments and the conversation are still read; the summary says "Issues that link a line: ؟"; no error message | not run |
| MT-150 | On a commit's page on github.com write a comment on the commit as a whole (not on a line), *Update*, open *Comments* | The screen opens (before this step a whole-commit comment broke it) and lists the comment as "Whole commit a1b2c3d"; a tap opens it on GitHub | not run |

## What the app wrote keeps its own look (P3.14)

With the app signed in and a repository on GitHub. The matching of what was sent with what is
read back is a JVM test; the screens are **not run** ([report](reports/2026-12-10-p3.14.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-151 | Write a comment in the app, send it (as a review comment, a commit comment or an issue), *Update*, open the file | The mark on its lines has the **colour of its type** (not purple); in the panel it has the type chip, "issue #N" (or the review / commit label), and **no `@name`** | not run |
| MT-152 | On github.com answer that comment from another account, *Update*, tap the mark | The first comment keeps its type colour and no `@`; the answer under it has the **purple badge with `@name`** | not run |
| MT-153 | On github.com write a comment or an issue **with the same account** the app uses, *Update* | It is purple with `@your-name`: it was not written in the app | not run |
| MT-154 | *Comments*: a thread whose last comment came from the app, and one whose last came from GitHub | The first shows the type chip (no `@`), the second the purple badge with `@name` | not run |
| MT-155 | Reply from the app under a GitHub thread, send it, *Update* | Your reply shows as "Reply to @name" with its status, not as `@you` from GitHub | not run |

## Taking back an element added to the same comment (P3.15)

In a Markdown file with at least three paragraphs, in comment mode. The viewer page side is a
browser check (20 checks, one new); the panels and the message are **not run**
([report](reports/2026-12-10-p3.15.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-156 | Pick a paragraph, *Add another element*, tap a second paragraph | The panel lists the second under the first with a **✕** at its end | not run |
| MT-157 | Tap that ✕ | The element leaves the list and its colour leaves the page; the first stays selected and can be extended and shrunk | not run |
| MT-158 | With two elements look at the first one's preview | It has a ✕ too; tapping it leaves the other as the comment's only element | not run |
| MT-159 | Pick a paragraph, *Add another element*, then *Undo adding* beside the hint "Tap another element" | The paragraph is again the one being picked (the + and − buttons work on it), and the hint is gone | not run |
| MT-160 | Remove the only element, or remove the element being picked while another is kept | Nothing left: the "pick a block" hint returns. Another kept: it becomes the one being picked, the app waits for nothing | not run |
| MT-161 | Open a saved comment -> *Edit* -> *Add another element*, tap a paragraph, *Add to the comment* | A message "Added to the comment" with *Undo*; *Undo* returns the comment to what it was (its second mark leaves the page) | not run |
| MT-162 | The same, then edit the comment and tap *Undo* on the old message | Nothing changes: the comment was edited since | not run |

## Sorting the repositories (P4.6)

With at least two repositories added. The order and the opening time are `core` tests
(6, [report](reports/2026-12-10-p4.6.md)); the menu and the list are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-163 | Open the home screen with two or more repositories | A sort button (three lines) sits in the top bar beside *Update all*; with one repository it is hidden | not run |
| MT-164 | Tap it | A menu with *Date added*, *Last opened*, *Name*; the current one is bold with an arrow (up: ascending) | not run |
| MT-165 | Choose *Name* | The list is A to Z ignoring case; choose *Name* again: the arrow turns down and the list is Z to A | not run |
| MT-166 | Choose *Last opened*, open the second repository, press back until the home screen | The second repository is now first (latest opening first); the button's arrow points down | not run |
| MT-167 | Choose *Date added* | The oldest added is first, as the list always was; close and reopen the app: the choice and its direction are kept | not run |
| MT-168 | Update the app over an older installation that has repositories | They keep their order (date added, oldest first); a repository never opened sorts by its adding time under *Last opened* | not run |

## Searching by name (P4.2)

In a folder of a repository with nested folders. The search itself is `core` tests (8,
[report](reports/2026-12-10-p4.2.md)); the screen is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-169 | Open a folder, tap the magnifier in the bar | A field takes the focus with the keyboard, a line "Searching in <the open path>", and a hint about how words match | not run |
| MT-170 | Type part of a file name in any letter case | After a short pause the files and folders whose **name** has it are listed, the best match first (the exact name, then names that start with it); a result inside a subfolder shows its folder under the name; a line counts the results | not run |
| MT-171 | Type two words; then a word with a slash such as `adr/00` | Both words must be in the name; the word with a slash is matched against the path under the open folder | not run |
| MT-172 | Tap a file result, press back; tap a folder result; long-press a result | The file opens; back returns to the folder with the search closed; the folder opens in the same tab; a long press opens a background tab | not run |
| MT-173 | Open a **commit's tree** (from History) or a marked comparison, search a name | The search is at that commit; a changed file shows its colour and "modified" and opens as a comparison; a file deleted since the base is struck through in red and opens its deleted comparison; a folder shows "N files changed here" | not run |
| MT-174 | Search inside a subfolder | Only what is under it is found (a sibling folder with the same prefix is not); the open folder itself is not a result | not run |
| MT-175 | Set the file filter to Markdown only, search for a name of another kind | A line says the filter is on; the hidden files are not found | not run |
| MT-176 | With a hardware keyboard press Enter, then Escape; on the screen keyboard use its search key; press the system back while searching | Enter and the search key open the first result; Escape and back close the search first (a second back leaves the screen); the ✕ clears the text, and closes when it is empty | not run |
| MT-177 | Search an Arabic file name | It is found; the path under it stays left to right | not run |
| MT-178 | Search in a large repository (thousands of files) | The first results come after a short wait with a progress bar; typing more does not freeze the screen | not run |

## Copying the path up to a part (P4.7)

In a folder two or more levels deep. The text chosen is a `core` test (4,
[report](reports/2026-12-10-p4.7.md)); the bar is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-179 | In `docs/adr/x`, long-press the part `docs` in the path bar, then paste somewhere | The device buzzes; the pasted text is the repository's name then `docs` (`handbook/docs`, since P4.33), not `…/docs/adr/x`. Before Android 13 a message "Copied: …" shows; from Android 13 the system's own confirmation | not run |
| MT-180 | Long-press the middle part `adr` | The repository's name then `docs/adr` (up to it, nothing after) | not run |
| MT-181 | Long-press the **last** part (the open folder, now bold) | The repository's name and the whole open path are copied; a tap on it does nothing. Before this step it was a disabled button that answered no press | not run |
| MT-182 | Long-press the repository name at the start of the bar | The repository's name is copied | not run |
| MT-183 | Tap a part | That folder opens, as before | not run |
| MT-184 | A folder with Arabic names and a space in a name | They are copied exactly | not run |

## Searching text inside files (P4.8)

In a repository with a few Markdown files, one of them Arabic with diacritics. The matching and the
scan are `core` tests (7, [report](reports/2026-12-10-p4.8.md)); the screen is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-185 | Open the magnifier in a folder, choose *Text in files* | The hint says what is searched (a word or a sentence of two letters at least, ignoring Arabic diacritics, and case unless *Case* is on, [P4.10](#search-options-regex-whole-word-case-p410)); the same text field is kept | not run |
| MT-186 | Type a sentence that is in two files | After a short pause a progress bar, then "N matches in M files"; each result is the line with the match **highlighted**, and under it `path:line` | not run |
| MT-187 | Tap a result | The file opens at that line, which is highlighted in the page (a Markdown file too); back returns to the folder with the search open as it was ([P4.11](#find-in-the-open-file-carried-from-the-search-p411)) | not run |
| MT-188 | Long-press a result | The file opens in a background tab | not run |
| MT-189 | Type `الكتاب` where the file has `الْكِتَابُ`, and the reverse | Both find it, and the whole vocalised word is highlighted | not run |
| MT-190 | Search from a subfolder, then from the root | Only the files under the open path are searched | not run |
| MT-191 | Open an old commit (from History), search a sentence that was later removed | It is found there and not at the latest version | not run |
| MT-192 | Search a very common word (such as `the`) | The first matches only, with a line saying more were left; typing more narrows | not run |
| MT-193 | Search in a repository with a file over 1 MB | A line says how many files over 1 MB were not searched; binary files (images) are not listed | not run |
| MT-194 | Type, then keep typing quickly, in a large repository | One search runs after the typing stops; the old results stay until the new ones come; no freeze | not run |
| MT-195 | File filter on Markdown only, search a word that is in a `.kt` file | A line says the filter is on; the `.kt` file is not searched | not run |

## Fitting tables to the screen (P4.9)

A Markdown file with a table of three columns, one with a long sentence and one with a long path
without spaces, and an Arabic table, opened on a phone held upright. The widths and the width tools
are checked in a browser (8 [viewer checks](README.md#viewer-check),
[report](reports/2026-12-13-p4.9.md)); in the app they are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-196 | Open the file with the default settings (*Wide tables: Fit screen*) | The tables are as wide as the screen and do not scroll sideways; the short column keeps its width, the long ones wrap; a path without spaces breaks inside the word only when it must | not run |
| MT-197 | Settings, *Wide tables: Screen ×*, move the slider to 1.5, back to the file | The table is one and a half screens wide and scrolls sideways; fewer words are broken | not run |
| MT-198 | *Wide tables: Scroll* | The table is as before this step: its own widths, scrolling sideways | not run |
| MT-199 | Long-press the header of the long column | The column is tinted, a handle shows at its edge and a bar at the bottom (−, +, Auto, Reset table, ✓); no text selection starts | not run |
| MT-200 | Tap + twice, then − | The column grows, the other long columns give way so the table still fits; − narrows it | not run |
| MT-201 | Drag the handle | The column follows the finger; in the Arabic table dragging to the left widens | not run |
| MT-202 | Tap ✓, leave the file, open it again (also after closing the app) | The width chosen is kept | not run |
| MT-203 | Long-press the header again, tap *Auto*, then *Reset table* | The column follows the table again; *Reset table* drops every width fixed in that table | not run |
| MT-204 | While the bar shows, tap elsewhere in the page | The bar closes; the width is kept | not run |
| MT-205 | Turn the phone sideways | The tables are fitted again to the new width | not run |
| MT-206 | In comment mode, long-press a header | Nothing about widths happens; picking a block works as before | not run |
| MT-207 | Long-press a link inside a table header | The link opens in a new tab, as before | not run |

## Side-by-side comparison (P4.4)

A Markdown file and a code file changed between two commits, opened as comparisons on a tablet (or an
emulator with a wide screen) and on a phone. The layout is checked in a browser (6 viewer tests and 4
[viewer checks](README.md#viewer-check), [report](reports/2026-12-13-p4.4.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-208 | On a phone held upright, open the Markdown comparison (setting *Comparison layout: Automatic*) | Inline, as before | not run |
| MT-209 | Turn the phone (or use a tablet held sideways, 840 dp wide or more) | Side by side: the old version on the side where reading starts (right in an Arabic file), the new on the other; unchanged blocks on both sides, a removed block beside a hatched gap, an added one likewise; in a changed paragraph the removed words are marked on the old side and the added ones on the new side | not run |
| MT-210 | A changed table | Two tables: the removed row tinted on the old side, the added row on the new side, a changed cell's words marked on their own side | not run |
| MT-211 | The arrows (next and previous change) | They go from changed row to changed row | not run |
| MT-212 | Open the code comparison side by side | Four columns: old number, old line, new number, new line; a changed line and its new form in one row with the changed letters marked; long lines wrap; *N unchanged lines* opens a fold | not run |
| MT-213 | Comment mode in a side-by-side comparison: tap the old side, then the new side | The old side picks nothing; the new side picks its block with its lines; the comment marks show on the new side | not run |
| MT-214 | Settings, *Comparison layout: Inline*, on the tablet | Inline even on the wide screen; *Side by side* on the phone shows two narrow columns | not run |
| MT-215 | With the side panel of changed files open on the tablet | The page is narrower; below 840 px the comparison is inline | not run |

## Formulas and diagrams (P4.3)

A Markdown file with formulas in an Arabic and an English paragraph (`$...$`, `` $`...`$ ``, `$$` lines,
a ` ```math ` block), a sentence with prices (`$5 and $10`), a ` ```mermaid ` flowchart, a sequence
diagram and a broken one; and a commit that changes a formula and a diagram. Drawing is checked in a
browser (7 viewer tests and 5 [viewer checks](README.md#viewer-check),
[report](reports/2026-12-13-p4.3.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-216 | Open the file | The inline formulas are drawn in place, left to right inside the Arabic line, at the size of the text; the `$$` and ` ```math ` formulas are centered on their own lines | not run |
| MT-217 | Look at the sentence with prices | `$5 and $10` stays text | not run |
| MT-218 | Look at the flowchart and the sequence diagram | Drawn as diagrams; a wide one is made smaller to fit the width; Arabic labels read right | not run |
| MT-219 | Look at the broken diagram | Its text stays, with a red line under it: *The diagram could not be drawn: ...* (in Arabic: *تعذّر رسم المخطط*) | not run |
| MT-220 | Settings, *Theme: Dark*, back to the file | The diagram is drawn again in dark colours; the formulas take the text colour | not run |
| MT-221 | Open the file for the first time after starting the app, in flight mode | Formulas and diagrams are drawn: nothing comes from the network; the first diagram takes a moment, the next file is quicker | not run |
| MT-222 | Comment mode: tap a display formula, then a diagram | The whole block is picked with its source lines (the `$$` lines, the fence lines); the comment mark is shown on it | not run |
| MT-223 | Compare the commit that changes an inline formula | The old formula struck through, the new one marked as added, each drawn | not run |
| MT-224 | In the same comparison: the changed display formula and the changed diagram | The old block and the new block drawn whole, one after the other (side by side on a tablet); no marks inside the drawing | not run |
| MT-225 | A file with a long display formula on a phone | The formula scrolls sideways alone; the page does not | not run |
| MT-226 | Open a file without formulas or diagrams, then go back and forth in the tab's history | Opens as quickly as before; the place in the file is kept after going back to the file with diagrams | not run |

## Search options: regex, whole word, case (P4.10)

A folder whose files have `Error` and `error`, `cat` inside `concatenate` and alone, an Arabic word
inside a longer word (`كتاب` in `الكتاب`) and alone with diacritics, and lines like `took 120 ms`. The
matching is checked by JVM tests ([report](reports/2026-12-14-p4.10.md)); the pane is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-227 | Magnifier, *Text in files* | Under the field three chips: `.*` *Regex*, `W` *Word*, `Aa` *Case*, all off; *Names* shows no chips | not run |
| MT-228 | Type `error`, then turn *Case* on, then type `Error` | Off: both lines; on: no result for `error` written in small letters only where the file has `Error`, and `Error` finds only that line | not run |
| MT-229 | *Word* on, search `cat`, then `كتاب` | Only the lines where `cat` stands alone; `كتابٌ` alone is found with its diacritic highlighted, `الكتاب` is not | not run |
| MT-230 | *Regex* on, search `\d+ ms` | `120 ms` highlighted in its line | not run |
| MT-231 | *Regex* on, type `a(b` | Instead of results: *Not a valid regular expression: ...* with the reason; no progress bar | not run |
| MT-232 | *Regex* on, a slow expression such as `(a+)+b` in a folder with long lines, then change the text at once | The search stops and the new one starts; the app does not freeze | not run |
| MT-233 | Close the app and open the search again | The chips keep their state | not run |
| MT-234 | With a keyboard: Alt+R, Alt+W, Alt+C in the field | Each turns its chip on and off | not run |

## Find in the open file, carried from the search (P4.11)

A Markdown file where a word is written with and without diacritics and once half in bold, a code
file, and a comparison. Marking and moving are checked in a browser (5 viewer tests and 4
[viewer checks](README.md#viewer-check), [report](reports/2026-12-14-p4.11.md)); in the app it is
**not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-235 | Open a Markdown file; the magnifier in the top bar | A bar under the top bar: the field (keyboard open), ↑ ↓ ✕ and the chips `.*` `W` `Aa`; *File history* moved to the menu ⋮ | not run |
| MT-236 | Type a word that is in the file three times, once with diacritics | Every match yellow, the first orange and scrolled to; the field says *1 of 3* | not run |
| MT-237 | ↓ three times, then ↑ | 2, 3, back to 1, then 3; the page follows the orange match | not run |
| MT-238 | Search two words where the second is bold in the file | Found as one match | not run |
| MT-239 | A word that is not there | *No match* in red, nothing marked | not run |
| MT-240 | Turn on *Word*, *Case*, *Regex* in turn (the same chips as the search in files) | The marks change at once, the page is not drawn again; an invalid expression shows its reason under the field | not run |
| MT-241 | ✕, or Back | The bar closes and the marks go; Back then leaves the file as before | not run |
| MT-242 | In a folder: magnifier, *Text in files*, type a word, tap a result in the middle of a file | The file opens at that line with the bar open, the word in the field, every match marked and **the one on that line** orange (for example *4 of 9*) | not run |
| MT-243 | Back from that file | The folder with the search open again, the same text and mode, the results listed | not run |
| MT-244 | ✕ in that search, open another folder, come back | The search stays closed | not run |
| MT-245 | Long-press a result | It opens in a background tab with the search done there too; the search in the folder stays as it is | not run |
| MT-246 | A comparison: menu ⋮ -> *Find in file* | Matches marked on both sides (deleted and added text too) | not run |
| MT-247 | Desktop or a keyboard: Ctrl+F in the page, Enter, Shift+Enter, F3, Escape | Ctrl+F opens the bar; Enter and F3 next, Shift+Enter and Shift+F3 previous; Escape closes it | not run |

## Sample documents (P4.12)

The documents in [`samples/`](../../samples/README.md), opened from this repository in the app. Each
one is drawn in a browser by the [viewer check](README.md#viewer-check), which counts its errors
([report](reports/2026-12-14-p4.12.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-248 | Open `samples/README.md`, follow each link in the table | Each document opens; the table, the quote and the headings right to left | not run |
| MT-249 | `01-text.md`: scroll through | Each paragraph and item in its own direction; the English item in the Arabic list has its bullet on its left, inside the page; the list from five starts at 5; `<details>` opens on a tap | not run |
| MT-250 | `02-math.md`, then the dark theme | Every formula drawn, the wide ones scroll inside their block; the two intended errors in red; the formulas readable in the dark theme | not run |
| MT-251 | `03-diagrams.md` on a phone held upright, then turned | 20 diagrams drawn; the long chain of boxes, the packet and the timeline scroll sideways instead of becoming too small to read; the three at the end show their text and a red box with the reason, the broken one with its line and a caret | not run |
| MT-252 | `09-forced-ltr.md`; the direction button | The Arabic text left to right; *Front matter* folded at the top; the direction menu says it is set in the file | not run |
| MT-253 | `10-compare.md`: ⋮ -> *File history*, compare the two versions; again on a wide screen | Changed words marked inside their lines, the added and removed items, rows, paragraph and block, the renamed heading, the changed formula and diagram drawn on both sides; side by side on the wide screen | not run |

## Background updates (P4.1)

Two repositories cloned from a server the test machine can push to (or the fake GitHub), and a
commit pushed to each between the steps. The decisions are JVM tests
([report](reports/2026-12-14-p4.1.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-254 | Settings -> *Background updates*: turn on *Check the repositories for changes* on Android 13 or later | Android asks to allow notifications; the interval (1 h to 24 h, 6 h chosen) and *Only on Wi-Fi* appear | not run |
| MT-255 | Refuse the notifications | A red line says the repositories are still updated, without a notification | not run |
| MT-256 | With notifications allowed: push a commit to one repository, then run the job (`adb shell cmd jobscheduler run -f io.github.ehabshweiki.repolens 1001`) | A notification *name: N files changed*, *Since you last opened it* and the line counts; the home card says *New since you last opened it* in bold | not run |
| MT-257 | Push another commit to the same repository, run the job again, without opening the app | One notification, with the files of **both** commits; the card counts both | not run |
| MT-258 | Tap the notification | The app opens on that repository's changed files, from before the first commit to after the second | not run |
| MT-259 | Back to the home screen | The card is no longer bold; the next check counts from here | not run |
| MT-260 | Push to both repositories, run the job | *Repositories with new changes: 2*, a line for each; a tap opens the home screen; opening one repository keeps the notification, opening the second removes it | not run |
| MT-261 | Run the job with nothing new | No notification | not run |
| MT-262 | *Update* a repository by hand, then run the job at once | That repository is not fetched again (updated less than half the interval ago) | not run |
| MT-263 | Restart the phone; `adb shell dumpsys jobscheduler \| grep docsreader` | The job is still scheduled; turning the switch off removes it | not run |

## Folders for the repositories (P4.14)

Five repositories or more on the home screen. The rules are JVM tests
([report](reports/2026-12-14-p4.14.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-264 | Home: the *New folder* button, type a name, Enter | A folder card above the repositories, *Repositories: 0*; the same name again (any case) makes no second folder | not run |
| MT-265 | A repository's ⋮ -> *Move to folder…*, choose the folder | The repository leaves the home screen; the folder says *Repositories: 1* | not run |
| MT-266 | *Move to folder…* on another repository, type a new name in the field, Enter | A new folder with that repository in it | not run |
| MT-267 | Tap a folder | Its name in the bar, only its repositories, sorted as the home screen; back returns to the home screen | not run |
| MT-268 | Inside the folder: *Add repository*, clone one | The new repository is in this folder, and opens when the clone ends | not run |
| MT-269 | Change the order (added, last opened, name, both ways) on the home screen | Folders and repositories each follow it; inside a folder the same order | not run |
| MT-270 | With background updates on (P4.1), a change in a repository that is in a folder | The folder card shows *New changes: 1* in bold; inside it, the repository is bold | not run |
| MT-271 | Folder ⋮ -> *Rename folder*, then *Remove folder* | The new name on the card and in the tab; after removing, its repositories are on the home screen again, none deleted; a tab that was on the folder goes back | not run |

## Where a repository is kept (P4.15)

One full clone and one shallow clone. The layout and the count are JVM tests
([report](reports/2026-12-14-p4.15.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-272 | Home: a repository's ⋮ -> *Storage location* | The path `/data/user/0/io.github.ehabshweiki.repolens/files/repos/...` left to right; *Measuring the size…*, then the size and the number of files; the text says the copy is bare and in the app's private storage | not run |
| MT-273 | The copy button, then paste in another app | The path pasted whole | not run |
| MT-274 | Open a repository; ⋮ in its bar | *Switch branch* and *Storage location*, the same dialog; at an old commit only *Storage location* | not run |
| MT-275 | The shallow clone's *Storage location* | It says the copy holds the last commit only; the size is smaller than the full clone's | not run |

## Local files added by hand (P4.16)

A repository with a `docs/` folder and an image in it; on the phone, two Markdown files, one of them
named as a file in `docs/`, and one that links to `images/x.png` of the repository. The rules are JVM
tests ([report](reports/2026-12-14-p4.16.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-276 | Open `docs/`; ⋮ -> *Add local files…*, pick one file | The system's file picker; the file opens at once, with *Local · no history* under the bar and *Added by hand on this device, outside git…* | not run |
| MT-277 | Back to `docs/` | The file in the list with the badge and a delete button; the git files as before | not run |
| MT-278 | *Add local files…* again, pick the file named as a file in `docs/` and another | *Local files added: 2*; the first is `name (2).md`, the git file is untouched | not run |
| MT-279 | Open the local file that links to the repository's image and to a git file | The image is shown; the link opens the git file | not run |
| MT-280 | In the local file's bar | No history, no compare, no comment button; ⋮ has no *File history* nor *Share link*, and has *Delete local file* | not run |
| MT-281 | *Update* the repository, then switch to another branch and back | The local files are still there, in the same folders | not run |
| MT-282 | ⋮ -> *Storage location* | A *Local files (outside git)* part with its path, size and number of files | not run |
| MT-283 | Open an old commit's tree, and a comparison of two commits | No local file in them, and no *Add local files…* | not run |
| MT-284 | Delete a local file from the list, and another from its own ⋮ | A confirmation that it cannot be brought back; it is gone; the tab on it goes back; deleting the repository removes the `local/` folder too | not run |

## Lists and changed blocks in a comparison (P4.13)

The two versions of [`samples/10-compare.md`](../../samples/10-compare.md) in this repository. The
comparison is tested in Node and in a browser ([report](reports/2026-12-14-p4.13.md)); in the app
it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-285 | `10-compare.md`: ⋮ -> *File history*, compare the two versions; the list under *بنود تُضاف وتُحذف* | One list of four items: the removed item in its place, struck on red with a red bar; the added item last, on green with a green bar; the two others unmarked | not run |
| MT-286 | The end of the same comparison | The section *فقرة ستُحذف* and its paragraph struck as removed; the heading *عنوان تغيّر اسمه* with only *سيتغيّر* -> *تغيّر* marked; the added section last | not run |
| MT-287 | The same comparison on a wide screen (side by side), then with margin bars in the settings | The removed item on the old side only, the added on the new side only; with margin bars the items keep their colours and no word is marked | not run |
| MT-288 | Tap a removed item in comment mode, then an added one | The removed item cannot be picked; the added one is picked on its own line | not run |

## The VS Code extension's side preview (P4.5)

In VS Code, with the extension built from the branch `claude/android-docs-review-app-o86ym0` of
[markdown-rtl-diff](https://github.com/Ehab-Shweiki/markdown-rtl-diff) (commit `d04c2d9`) and this repository open. Its unit and integration tests pass
([report](reports/2026-12-14-p4.5.md)); these cases are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-289 | In a new git folder, commit the first version of the sample as `x.md` (`git show ddb7201:samples/10-compare.md`), then write the second version (`76891ac`) over it without committing; open `x.md`, the side preview (Ctrl+K Ctrl+R), and turn its diff on (against Git HEAD) | The list item by item and the table row by row, as in MT-285; the heading *عنوان تغيّر اسمه* renamed and the section before it removed | not run |
| MT-290 | Change the description of an image in a Markdown file and look at the preview's diff | The image is shown, its description not broken by diff marks | not run |
| MT-291 | A heading `## snake_case  name` and a link `[x](#snake_case--name)` in the preview | The link goes to the heading, as on GitHub | not run |

## The layout in the ⋮ of a comparison, raw HTML in a comparison (P4.17)

Any repository, and this one for its `README.md`. The fix is tested in Node and in a browser
([report](reports/2026-12-14-p4.17.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-292 | Open any comparison, then its ⋮ | Under *Comparison layout*: *Automatic*, *Inline*, *Side by side*, the current one checked; no *Margin bars only* or *Highlight words* item | not run |
| MT-293 | On a phone: ⋮ -> *Side by side*, then ⋮ -> *Inline*, then open *Settings* | The comparison is drawn side by side at once, then inline; *Settings* shows *Inline* | not run |
| MT-294 | This repository's `README.md`: ⋮ -> *File history*, compare an old version with the latest, side by side | Every row in two equal columns across the whole width, the old on one side and the new on the other, right to left; no half of the page left empty | not run |
| MT-295 | The same comparison inline, then ⋮ -> *Text diff* with *Side by side* | Inline: the whole file right to left as before, its changed blocks marked; the text comparison side by side line by line | not run |

## The desktop app (P5.1)

On Windows, from the MSI in the `repo-lens-rtl-windows` artifact of the `build`
workflow (its `desktop` job), and any public repository. The app was run under Xvfb on
Linux by its smoke mode ([report](reports/2026-12-14-p5.1.md)); on Windows it is **not
run** by hand.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-296 | Install the MSI, then start *RepoLens RTL* from the Start menu | The window *RepoLens RTL* opens right to left. The first start can take a few seconds while Chromium's files are unpacked; the next ones do not | not run |
| MT-297 | Paste a public repository's `https` link in the field at the top and press Enter | A progress line under the bar, then the repository in the list with its branch, its folders below, and its `README.md` open in the viewer, right to left | not run |
| MT-298 | Click a folder, then ↑ beside the path, then go in again and press Alt+↑ | The folder's files; ↑ goes back to the parent, and so does Alt+↑ | not run |
| MT-299 | Open a file with formulas and one with Mermaid diagrams | Formulas and diagrams drawn as on the phone; a broken diagram keeps its text with the line saying why | not run |
| MT-300 | Click a link in the viewer to another file of the repository, then one to a folder | The file opens and its row is marked in the list; the folder opens in the list | not run |
| MT-301 | Click a link to another site | It opens in the default browser; the viewer stays on the file | not run |
| MT-302 | Close the app and start it again | The repositories are still there, the first one chosen and its `README.md` open | not run |
| MT-303 | Choose a repository, then the bin beside it | It leaves the list, and its folder under `%LOCALAPPDATA%\RepoLensRTL\repos` is deleted | not run |
| MT-304 | Set Windows to the dark mode, then start the app | The window and the viewer are dark | not run |
| MT-305 | A repository with `.github` and `.gitignore` at its top | The list shows `.github` and `.gitignore` with the dot first, not `github.` | not run |

## Comparing two files, a long press opens a menu (P4.18)

This repository on the phone. `samples/01-text.md` is *A* and `samples/10-compare.md` is *B*. The rules are
tested on the JVM and the comparisons in the viewer in Chromium
([report](reports/2026-12-14-p4.18.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-306 | In `samples`, a long press on *A* | A menu: *Open in new tab*, *Compare with another file…*, *Copy path*; nothing opens | not run |
| MT-307 | A long press on the folder `samples/code` | *Open in new tab* and *Copy path*, no *Compare* | not run |
| MT-308 | A long press on *A* -> *Compare with another file…*, then a tap on *B* | A bar under the path: «اضغط ملفاً لمقارنة «01-text.md» به», *A*'s row coloured; the tap opens the comparison: title `01-text.md`, under it «مقارنة مع: 10-compare.md», the tab named `01-text.md ⇄ 10-compare.md`, the changes marked | not run |
| MT-309 | Start as in MT-308, then *Cancel* in the bar; start again, then Back | The bar goes and a tap opens files again; Back removes the bar and stays in the folder | not run |
| MT-310 | Start as in MT-308, go to the root, open the search, type `compare`, tap `10-compare.md`; again with the search in text, tapping a result | Each tap opens the comparison of *A* with that file; Back finds the search as it was | not run |
| MT-311 | Start as in MT-308 and tap *A* itself | «هذا هو الملف نفسه: اختر ملفاً آخر»; the bar stays | not run |
| MT-312 | Start as in MT-308, then a long press on *B* | *Compare «01-text.md» with this file*, *Open*, *Open in new tab*, *Copy path*; *Open* opens *B* alone and the bar is gone after Back | not run |
| MT-313 | Open *A*, tap ⇄, then *Compare with another file…* at the top of the sheet, then tap *B* | `samples` opens with the bar; the tap opens the comparison; Back goes to the folder, Back again to *A* | not run |
| MT-314 | In that comparison, ⋮ -> *Swap sides*; then ⋮ again | Title `10-compare.md`, «مقارنة مع: 01-text.md», added and removed swapped. The ⋮ has *Open 10-compare.md* and *Open 01-text.md*, each opening its file; *Text diff* and the arrows work; on a tablet no side panel of files | not run |
| MT-315 | Add a local file by hand (⋮ of the folder -> *Add local files…*), open it, tap ⇄, tap *A* | ⇄ goes straight to the folder with the bar; the comparison opens with no comment button; after *Swap sides* the subtitle says «01-text.md · محلي» | not run |
| MT-316 | History -> a long press on a commit -> *All files of this commit, with what changed marked*, a long press on a file -> *Compare with another file…*, tap another file | Both files at that commit; the subtitle shows the base with its short commit id | not run |
| MT-317 | In `samples/06-links-images.md`, a long press on a link to another file | A sheet with the path: *Open*, *Open in new tab*, *Compare the open file with it*, *Copy path*; *Compare* opens the comparison of the open file with the linked one | not run |
| MT-318 | A long press on a link to another site | *Open in browser*, *Copy link*, *Share link*; nothing opens before a choice | not run |
| MT-319 | An update's list of changed files (or a commit's), a long press on a file | *Open in new tab*, *View this version*, *Copy path* (no *View* for a deleted file) | not run |
| MT-320 | Close the app with a comparison of two files open in a tab, and start it again | The tab shows the same comparison | not run |

## Forward, the files tree beside a file, a page exported (P4.19)

This repository on a phone, and on a tablet (or a window wider than 720 dp). The tree and the name
of an exported page are tested on the JVM, and the export in the viewer in Chromium
([report](reports/2026-12-14-p4.19.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-321 | Open `README.md`, follow a link to `docs/progress.md`, then Back | After Back a forward arrow shows beside the back arrow in the bar; it opens `docs/progress.md` again at its place, and then goes | not run |
| MT-322 | With a keyboard: Alt+← then Alt+→; with a mouse: its back and forward buttons | Back and forward as the arrows; nothing when there is nowhere to go | not run |
| MT-323 | On a phone, open `samples/01-text.md`, ⋮ -> *Show the files tree* | A panel slides over the file from the start side, with a shade over the rest; «الملفات (n)» at its top; `samples` opened, `01-text.md` marked, folders first | not run |
| MT-324 | In that panel tap `10-compare.md`; open the panel again and tap outside it; open it again and press Back | The file opens and the panel closes; a tap outside and Back close it and stay on the file | not run |
| MT-325 | In the panel, tap a folder's row; then the button that folds all | The folder opens under its row and closes on a second tap; all fold, and the folders of the next file opened open again | not run |
| MT-326 | A long press on a file in the panel | *Open in new tab*, *Compare the open file with it*, *Copy path*; *Compare* opens the comparison of the open file with it | not run |
| MT-327 | A long press on a folder in the panel | *Open the folder* opens it in the files screen; *Copy path* | not run |
| MT-328 | On a tablet, ⋮ -> *Show the files tree*, open another file, then close the app and start it again | The tree stays beside the viewer for every file, and after the restart, until *Hide the files tree* | not run |
| MT-329 | A file at an old commit (the file's History -> a commit -> *View this version*), then the tree | The files of that commit; a tap opens a file at the same commit | not run |
| MT-330 | Add a local file (⋮ of a folder -> *Add local files…*), open a file at the branch's tip, show the tree | The local file in its folder with its badge; it opens as a local file | not run |
| MT-331 | On a phone, compare a file with an older commit, then ⋮ -> the list of changed files | It slides over the comparison as the tree does; a tap on a file opens its comparison and closes the list | not run |
| MT-332 | Compare `samples/10-compare.md` with its first version, search for a word, write a comment on a block; ⋮ -> *Export as an HTML page…* -> *Share*, choose Files or a messaging app | A dialog says what the page holds; a file named `10-compare.md (ddb7201..<the branch>).html` is shared, a `/` in the branch's name written `_` | not run |
| MT-333 | Open that file in a phone's browser, and in a computer's | The comparison as in the app: added and removed coloured, deleted text struck, formulas and diagrams drawn; a header with the repository, the two sides and «+a أضيف · ~m عُدّل · −r حُذف»; no search marks and no comment marks; on the phone one column, unchanged blocks once | not run |
| MT-334 | ⋮ -> *Export as an HTML page…* -> *Save to the device…*, choose Downloads | The system's picker with the name filled in; «حُفظت الصفحة»; the file opens in a browser | not run |
| MT-335 | Export a comparison of a long code file with folded lines, open it in a browser, tap a folded row | The lines open as in the app | not run |
| MT-336 | Export `samples/06-links-images.md` of a repository cloned from GitHub, open it without a connection, then tap a link to another file of the repository | The images show without a connection; with a connection the link opens the file on github.com at the commit shown | not run |
| MT-337 | In the dark theme, export `samples/03-diagrams.md` | The page is dark, the diagrams as shown | not run |
| MT-338 | Open an image of the repository, then its ⋮ | No *Export as an HTML page…* | not run |

## The files tree in every folder, *Expand all*, the export's options (P4.20)

This repository on a phone, and on a tablet (or a window wider than 720 dp). The export's options are
tested in the viewer in Chromium and the file's name on the JVM ([report](reports/2026-12-14-p4.20.md));
in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-339 | Open `samples/01-text.md`, show the files tree, tap the button that expands all, then the one that folds all | Every folder opens, then all fold; the buttons are at the top of the panel beside «الملفات (n)» | not run |
| MT-340 | On a phone, open the folder `samples/code` with no file open, ⋮ -> *Show the files tree*; on a tablet the same, then open a file | On the phone the panel slides over the files screen, `samples` and `code` opened, `code` marked; a tap outside and Back close it. On the tablet it stays beside the files screen and beside the file opened next; *Hide the files tree* in either ⋮ hides it in both | not run |
| MT-341 | In that panel, tap a file; tap a folder's row; a long press on a folder, then on a file | The file opens; the folder opens and folds under its row; a folder's menu has *Open the folder*, *Open in new tab*, *Copy path*; a file's has *Open in new tab*, *Compare with another file…*, *Copy path* | not run |
| MT-342 | A long press on `samples/01-text.md` -> *Compare with another file…*, then tap `10-compare.md` in the side tree | The comparison of the two files opens, as from the list | not run |
| MT-343 | History -> a long press on a commit -> *All files of this commit…*, then the tree from the ⋮ | The files of that commit; a tap opens a file at that commit | not run |
| MT-344 | On a phone, compare `samples/10-compare.md` with its first version (inline), ⋮ -> *Export as an HTML page…*: choose *Side by side*, then *Share*; again on a tablet showing it side by side, choosing *Inline* | The dialog shows the layout with the one shown chosen; the page is in the layout chosen, with formulas and diagrams; the comparison on the screen did not change | not run |
| MT-345 | Export a comparison of versions with the repository's details unchecked (as it starts), then again with them checked | Unchecked: the header has the file's name and what changed only, links to the repository's files are plain text, the name is `10-compare.md (changes).html`. Checked: the repository, the two sides, links to its platform and the name with the versions, as in P4.19; the choice is kept for the next export | not run |

## Quick notes on highlighted phrases (P4.21)

This repository on a phone. `samples/01-text.md` is *A*. Notes are tested in core on the JVM and in
the viewer in Chromium ([report](reports/2026-12-14-p4.21.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-346 | Open *A*, long-press a word in a paragraph and drag a handle over a few words | Android's selection bar, and a *Note* button above the comment button | not run |
| MT-347 | Tap *Note*, write «تحقّق من هذا», *Save* | The panel shows the phrase in «» and a text field with the keyboard; the phrase stays marked while writing; after *Save* «حُفظت الملاحظة على هذا الجهاز», the phrase green with a 📝 after it | not run |
| MT-348 | Highlight another phrase in the same paragraph and note it; then highlight a repeated word, its second time, and note it | Each phrase has its own mark and 📝; the repeated word is marked where it was highlighted, not its first time | not run |
| MT-349 | Tap a marked phrase, then its 📝 | A panel with that note: «على النص كما كان», the phrase, the text, *Delete* and *Edit*; *Edit* opens the text to change and *Save* changes it | not run |
| MT-350 | Close the app and start it again, open *A* | The notes are on their phrases | not run |
| MT-351 | With a note on a paragraph, open an older version of *A* from its History where that paragraph was different | The note on the paragraph if its phrase is there (a dashed line, «تغيّر عنصرها بعدها»), or the paragraph outlined if only alike, or a faded 📝 where it was if gone («حُذف ما كُتبت عليه», *Open its version* opens the version it was written on at its lines) | not run |
| MT-352 | Compare *A* with that older version | Notes on deleted words or a deleted paragraph sit on the red text with a dotted line («حُذفت عبارتها في هذه المقارنة»); the others as in the file | not run |
| MT-353 | ⋮ -> *Current*, then *Previous*, then *Both* | Only the notes on text as it was, then only the others, then all; the choice is kept for other files | not run |
| MT-354 | ⋮ -> *Notes on this file (n)* | All the notes of the file, with their state, what each was written on when it changed, and its version | not run |
| MT-355 | Delete a note, then *Undo* in the message; export the file as a page | The note goes and comes back; the exported page has the text and no note | not run |

## A table row whose words went into bold (P4.22)

A repository with a file whose table changed, between two versions, words that went into bold at the same time (the owner's
contract, clause 3). The diff is tested in Node and in Chromium ([report](reports/2026-12-14-p4.22.md)); in the app it is
**not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-356 | Compare the two versions, *Inline* | One table: the changed row in red with only its deleted words struck, and right under it the new row in green with its added words marked and its bold; the other changed rows once with their words marked. In comment mode the red row picks nothing and the green one is picked on its line | not run |
| MT-357 | The same comparison, *Side by side* | One table on each side, the row marked in each | not run |
| MT-358 | Export the comparison as a page, *Inline* | The page shows the table as in MT-356 | not run |

## One quick note on several phrases (P4.23)

This repository on a phone, `samples/01-text.md` as *A*. The notes are tested in core and in Chromium
([report](reports/2026-12-14-p4.23.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-359 | In *A* highlight a phrase, *Note*; then, with the panel open, highlight a phrase in another paragraph | Under the phrases, *+ Add the selected phrase*; without a new selection, a line saying to highlight another phrase | not run |
| MT-360 | *+ Add the selected phrase*, then add a third, write the note and *Save* | The panel lists the phrases as 1/3, 2/3, 3/3, each marked in the page while written; after saving each phrase is marked with its own 📝 and its order | not run |
| MT-361 | Tap the second phrase | The three phrases and their marks are brought out together; the panel shows the note with its three phrases in order under one date | not run |
| MT-362 | *Edit*, remove the first phrase with its ×, *Save* | The note keeps two phrases, now 1/2 and 2/2, and its date | not run |
| MT-363 | Open an older version of *A* where one of the paragraphs was different | Each phrase where it is found; the note in the list with the state of each phrase when they differ | not run |

## The desktop app: history and comparisons (P5.2)

On Windows, from the MSI of the `desktop` job, and a public repository with some history. The app
was run under Xvfb by its smoke mode, which opened a file's history and a comparison from it
([report](reports/2026-12-14-p5.2.md)); on Windows it is **not run** by hand.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-364 | Open a file, then *السجلّ* in the bar over it | A pane beside the viewer, *سجلّ الملف*: the file's commits, newest first, each with its title, author, date and id; *إخفاء السجلّ* closes it | not run |
| MT-365 | Click a commit in the pane, or its *مقارنة مع السابقة* | The file's change in that commit, compared with the commit below it; the bar says *مقارنة مع:* and the older commit's id, with its `+ ~ −` counts; *عرض الملف* opens that version alone | not run |
| MT-366 | *عرض* on an older commit, then *مع الحالية* on another | The file as it was in that commit; then the open version compared with the other commit, named by its id and title | not run |
| MT-367 | Open three places, then the back and forward arrows of the bar, then Alt+← and Alt+→ | They walk what was opened, and each place is back where it was scrolled; forward stops at the last one | not run |
| MT-368 | Open a file, *مقارنة مع ملف آخر…*, then click a folder and a file in the list | A bar asks to choose the other file, and *إلغاء* cancels it; the folder opens; the file finishes the comparison of the two; *تبديل الجهتين* swaps the sides; choosing the same file says so | not run |
| MT-369 | Choose a repository, then ↻ beside it (or F5) | A progress line, then «المستودع محدَّث.» or how many files changed | not run |
| MT-370 | Open a file; change it in a commit on GitHub; update | The file is drawn again from the new commit with the bar «تغيّر منذ آخر قراءة لك»; *عرض التغييرات* compares with what was read, named «آخر قراءة»; × closes the bar | not run |
| MT-371 | A file renamed in its history: open its history | The commit that renamed it says «كان اسمه» and the old path; *مقارنة مع السابقة* on it compares with the old path | not run |

## The desktop app: tabs, search, find in the file, settings (P5.2)

On Windows, from the MSI of the `desktop` job, and a public repository with some folders. The app
was run under Xvfb by its smoke mode, which searched the text and opened a hit with its search
running ([report](reports/2026-12-15-p5.2.md)); on Windows it is **not run** by hand.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-372 | Open a file, then + in the strip over the viewer (or Ctrl+T), then open another file | Two tabs, each titled by its file; the new one is shown; × on a tab (or Ctrl+W) closes it and the one beside it is shown | not run |
| MT-373 | With three tabs: Ctrl+Tab, Ctrl+Shift+Tab, and a click on a tab | The next, the previous, and the clicked tab are shown, each where it was scrolled, with its own back and forward; the list follows the folder of the file shown | not run |
| MT-374 | Hold Ctrl and click a file in the list, and a result of a search | Each opens in a new tab; the tab that was shown keeps its file | not run |
| MT-375 | Open three tabs, close the app, open it again | The same tabs, and the last one shown is shown again | not run |
| MT-376 | Write part of a name in *ابحث عن ملف أو مجلد هنا* with *الأسماء* | The files and folders under the open folder whose names match, with their count; a folder opens, a file opens; × clears the search and the list comes back | not run |
| MT-377 | *النص*, then a word, then each of *تعبير نمطي*, *كلمة كاملة* and *مطابقة حالة الأحرف* | The lines that match, grouped by file, each with its line number and the match marked; the counts follow each option; `(` with *تعبير نمطي* says «تعبير غير صالح» | not run |
| MT-378 | Click a line in the results of *النص* | Its file opens at that line, with the find bar under the viewer: the same word, «1 من n», and the match marked | not run |
| MT-379 | Ctrl+F in the app, then in the viewer; Enter, Shift+Enter, the arrows; Escape | The find bar opens with its field ready; Enter and the down arrow go to the next match, Shift+Enter and the up arrow to the previous; a word not in the file says «لا تطابق»; Escape or × closes it and the marks go | not run |
| MT-380 | ⚙, then change the theme, the direction, the font size, the wrapping of code, the tables, the layout and the detail of a comparison; close and open the app | The file or comparison shown is drawn again with each change at once; after the restart the choices are kept | not run |

## The desktop app: the files tree, local files, export (P5.2)

On Windows, from the MSI of the `desktop` job, and a public repository with folders and a Markdown
file with an emoji. The app was run under Xvfb by its smoke mode, which exported a page and opened a
local copy of the file in the tree ([report](reports/2026-12-15-p5.2-files.md)); on Windows it is **not run** by
hand.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-381 | Open a file in a folder, then *شجرة الملفات* beside the folder's name | The sidebar shows every file of the branch: folders first with their number of files, the shown file's folders open and its name in bold; a click on a folder opens or folds it, «›» and «‹» point the right way; *فتح الكل* and *طيّ الكل*; *قائمة المجلد* goes back to the list | not run |
| MT-382 | In the tree: a click on a file, a click with Ctrl, and *مقارنة مع ملف آخر…* then a file | The file opens; with Ctrl in a new tab; while comparing, the file finishes the comparison | not run |
| MT-383 | Close and open the app with the tree shown | The tree is shown again, with the shown file's folders open | not run |
| MT-384 | *إضافة ملفات محلية…*, then choose two files, one named like a file of the folder in git | Both are listed under the folder's files with the badge «محلي»; the one with the taken name gets «(2)»; one file alone opens at once | not run |
| MT-385 | Open a local Markdown file that shows an image of the repository by its relative path | It is drawn right to left with the image; the bar says «محلي · بلا تاريخ» and has no *السجلّ*; *مقارنة مع ملف آخر…* compares it with a file of git | not run |
| MT-386 | The bin on a local file, then *حذف* | It asks first; the file goes from the list and the tree, and a tab showing it goes back a step | not run |
| MT-387 | Open a file, ⤓ (*تصدير صفحة HTML…*), *حفظ…* | The system's save dialog proposes `<name>.html`; the saved page opens in a browser with the same look, right to left, with no repository name; the bar says where it was saved | not run |
| MT-388 | Open a comparison side by side, ⤓, choose *موحّد* and tick the repository's details | The name has both versions (`a1b2c3d..e4f5a6b`); the page is inline, and its head names the repository, *الجديد:* and *الأصل:* with each commit's id, title and date | not run |
| MT-389 | Export this repository's `README.md`, which has emoji (📝 🔄) | The page is saved whole, emoji included | not run |
| MT-390 | Remove a repository that has local files | Its local files are deleted with it | not run |

## The desktop app: quick notes (P5.2)

On Windows, from the MSI of the `desktop` job, and a public repository with a Markdown file that has
a history. The app was run under Xvfb by its smoke mode, which highlighted a word, wrote a note on it
and saw it drawn ([report](reports/2026-12-15-p5.2-notes.md)); on Windows it is **not run** by hand.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-391 | Highlight a phrase in a file with the mouse, then *ملاحظة على «…»* in the bar | A pane opens beside the viewer with the phrase, and the phrase stays highlighted in the page; the text field has the focus | not run |
| MT-392 | Write a text, then Ctrl+Enter (or *حفظ*) | «حُفظت الملاحظة على هذا الجهاز.»; the phrase is marked in green with a badge; the pane closes | not run |
| MT-393 | Start a note, highlight a second phrase, *+ إضافة العبارة المحدّدة*, then remove the first with × and add it again; save | The pane lists the phrases as 1/2 and 2/2; a removed phrase loses its highlight; after saving each phrase has its badge with its order | not run |
| MT-394 | Click a noted phrase or its badge | The pane lists its notes: the state, the commit and the date, the phrases in order, the text; *تعديل* changes the text and the phrases and keeps the date of writing; *حذف* asks in the pane, then deletes | not run |
| MT-395 | Write a note on an older version (from the history), then open the head of the branch where that paragraph changed | The note is drawn on the phrase where it still is, with «تغيّر عنصرها بعدها», *كُتبت على:* and the old text; *فتح نسختها* opens the version at its lines | not run |
| MT-396 | In a comparison, *الملاحظات* → *الحالية*, *السابقة*, *كلاهما*; then *ملاحظات هذا الملف (n)* | Only the notes of that kind are drawn, and the choice is kept after a restart; the second item lists every note of the file | not run |
| MT-397 | Start a note, then Escape; start another and open a different file | Escape cancels and the highlight goes; a note not saved is dropped with its page | not run |
| MT-398 | Open a local file, then an image | No note button and no *الملاحظات* menu | not run |
| MT-399 | Close and open the app; then remove the repository | The notes are still drawn after the restart; the repository's notes go with it | not run |
| MT-400 | With the MSI as installed (Chromium in a native window): open ⚙, ⤓ and *الملاحظات* | The settings dialog, the export dialog and the menu show above the page, not under it | not run |

## A changed nested list and a code fence (P4.24)

This repository on a phone (or the desktop app), its `README.md`: *History* → the commit `92b903b` →
*compare with the current*, inline. The comparison was rendered by the viewer's code in Node and in
Chromium ([report](reports/2026-12-15-p4.24.md)); in the app it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-401 | Look at the section *الميزات* | One list. Unchanged items and sub-items show once and plain; *تصفّح كالمتصفح* and *المقارنة* have a blue edge, their new sub-items are green in their place, and the long-press sub-item that was replaced shows its new text and the old one struck under it | not run |
| MT-402 | Look at the code under *البناء* | One code block: the two new `./gradlew :desktop:…` lines are marked green, the other lines once and plain | not run |
| MT-403 | Tap *تصفّح كالمتصفح* and a sub-item under it, *Comment* | The block picked is the item in the new file (its lines are the new file's), as in a file without a comparison | not run |
| MT-404 | The same comparison side by side (a tablet, or the desktop window wide) | Each side shows its list once; the new sub-items only on the new side, marked, and the replaced one struck on the old side | not run |
| MT-405 | Compare a file where an item's words went into bold (`- البحث في **الأسماء**` → `- **البحث في الأسماء**`) under which there are sub-items | The old item text above, struck in red, the new one under it with the sub-items once; not the whole list twice | not run |

## Moving between changes and their dots (P4.25)

This repository's `README.md`: *History* → the commit `92b903b` → *compare with the current*. The
viewer's moves were checked in Chromium and on the desktop under Xvfb ([report](reports/2026-12-15-p4.25.md));
in the app on a phone they are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-406 | Tap ↓ several times in the features list | Each tap stops at the next changed words or the next added sub-item, centred and lit for a moment, not at the whole list; the counter between the arrows goes `1/N`, `2/N`… | not run |
| MT-407 | Look at the right edge of the page, beside the scrollbar | A thin strip of dots, green for an addition, red for a deletion, blue for an edit, at the height of each change; the current one larger | not run |
| MT-408 | Tap a dot near the bottom of the strip | The page goes to that change and the counter shows its place | not run |
| MT-409 | Scroll by hand to the middle of the file, then tap ↓ | The first change below the top of the view, not the one after the last stop | not run |
| MT-410 | Compare a code file (a `.kt` with lines changed in two places) and tap ↓ | One stop for each group of changed lines | not run |
| MT-411 | On the desktop: F7 and Shift+F7 in a comparison | Next and previous change, as ↓ and ↑ beside the counter | not run |

## The repository on GitHub, its issues and pull requests (P4.26)

A repository on GitHub with open and closed issues and pull requests, one of them from a fork and one
with a review (this repository, or `Ehab-Shweiki/markdown-rtl-diff`, whose pull request #2 is open).
The calls, the page and its links were checked against a fake GitHub and in Chromium
([report](reports/2026-12-15-p4.26.md)); in the app on a phone they are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-412 | Open the repository at its root | Under the path, the chips *Issues*, *Pull requests* and *GitHub* ↗; the ⋮ holds the same three. A repository not on GitHub shows none of them | not run |
| MT-413 | Signed out, on a public repository: *Issues* | The open issues, newest update first: state, number, author, *updated …*, 💬 and labels; *Load more* after 30 | not run |
| MT-414 | Tap *Pull requests*, then *Closed*, then search a word and press Search; then Back | Each choice replaces the list (merged ones marked *Merged*); the search finds by the word; Back returns to the repository, not to each filter | not run |
| MT-415 | Tap an issue written in Arabic | Its page in the viewer: title, state, number, author, date, labels; the description right to left; the comments under it in order; `#N` opens that issue in the app, a link to a file of the repository opens the file | not run |
| MT-416 | Open a pull request with a review | `head → base` and the number of files above; the review with its verdict (approved, changes requested); a review comment with `path:line` that opens the file at that line; its replies quoted under it | not run |
| MT-417 | In that pull request: *Files changed (N)* | A progress bar while its branch is fetched, then the list of its changed files, the same as GitHub's *Files changed*; a tap opens a file as a comparison | not run |
| MT-418 | The same on a pull request from a fork | Its files open the same way | not run |
| MT-419 | *Reply* signed out, then signed in: write a reply and *Send* | Signed out: a message with *Sign in*. Signed in: *Reply sent*, the page read again with the reply at its end; github.com shows it | not run |
| MT-420 | In a file, a long press on a link to an issue of the same repository, then a tap on it | The menu offers *Open*, *Open in a new tab*, *Open in browser*, *Copy link*; a tap opens its page in the app; a link to another repository opens the browser | not run |
| MT-421 | Signed out, a private repository's *Issues*; then many lists in a row | *Not found, or the repository is private: …*; if GitHub's limit without an account is reached, a message saying signing in raises it | not run |
| MT-422 | ⋮ → *Open on GitHub* on a list and on a page; ↻ | The browser opens the same list (with its filter) or the same page; ↻ reads it again | not run |

## The desktop app: GitHub, issues and pull requests (P5.3)

On Windows, from the MSI of the `desktop` job, with the owner's GitHub account and a private
repository. The token kept and read back, an issue page and the panels were checked by the smoke run
and offscreen ([report](reports/2026-12-15-p5.3.md)); with the real GitHub and the owner's account they are
**not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-423 | *الدخول إلى GitHub* in the top bar, then *الدخول بحساب GitHub* | A short code; *نسخ الرمز وفتح GitHub* copies it and opens `github.com/login/device`; after the approval the window shows the account and the button shows `@login` | not run |
| MT-424 | Close the app and open it again; open `%LOCALAPPDATA%\RepoLensRTL\account.bin` in Notepad | Still signed in; the file holds no readable token | not run |
| MT-425 | Sign out, then sign in with a personal access token; then with a wrong one | `@login` with the right token; a message, not a crash, with the wrong one | not run |
| MT-426 | In the account window: the repositories the app reaches | Each with 🔒 when private and its description; *استنساخ* clones it and closes the window; an added one says *مضاف*; *اختيارها على GitHub ↗* opens the app's installation page | not run |
| MT-427 | F5 on a private repository; then sign out and clone another private one | The update fetches; signed out, the clone fails with a message that says to sign in | not run |
| MT-428 | Select a repository on GitHub: *Issues*, then *PRs*, *المغلق*, a word and Enter, *عرض المزيد*, ↻, ↗ | The list in the sidebar with state, number, author, update, comments and labels; each choice reads its list; ↗ opens the same list on GitHub. A repository not on GitHub shows no chips | not run |
| MT-429 | Click an issue written in Arabic; Ctrl+click another; Alt+← | Its page in the viewer, right to left, the tab named `#N`, its state and title in the bar; the other opens in a new tab; Back returns to what was shown before | not run |
| MT-430 | On a pull request: *الملفات المتغيرة (N)*; click a file; → in the sidebar | A progress line while its branch is fetched, then its files with their kind and +/− in the sidebar; a file opens as a comparison with the base branch; → returns to the list | not run |
| MT-431 | *رد* signed out; then signed in: write a reply and *إرسال* | Signed out: a note and a sign-in button; signed in: *أُرسل الرد.*, the page read again with the reply at its end, and github.com shows it | not run |
| MT-432 | In a file, a link to an issue of the same repository; a link to another repository | The first opens its page in the app; the second opens the browser | not run |
| MT-433 | Close the app with an issue's tab open, and open it again | The tab comes back and its page is read again | not run |
| MT-434 | *الخروج من GitHub* | The message says the token was deleted from this computer; `account.bin` is gone; a public repository's lists are still read | not run |

## The desktop app: comments (P5.3)

On Windows, from the MSI of the `desktop` job, with the owner's GitHub account, on a repository of
theirs that has a branch with an open pull request. Choosing a paragraph, saving a comment and its
badge were checked by the smoke run, and the panes looked at ([report](reports/2026-12-15-p5.3-comments.md)); with the
real GitHub they are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-435 | Open a file; *تعليق* in the viewer's bar; click a paragraph, then a line of a code block | The button becomes *إنهاء التعليق*; the clicked element is marked and the pane beside the viewer shows *تعليق جديد* with its lines and its text; the second click chooses the line instead; a link is not followed while the mode is on | not run |
| MT-436 | In the pane: *ضمّ الكتلة التالية* twice, then *استبعاد الأخيرة* | The lines grow by a block each time and shrink back; the quoted text follows | not run |
| MT-437 | *إضافة عنصر آخر*, then click another paragraph; *تراجع عن الإضافة*; add it again and ✕ beside it | It is listed under the first, after *وكذلك:*, with its lines; the undo and ✕ each remove it | not run |
| MT-438 | Select a few words of the chosen paragraph with the mouse; *التعليق على الجملة المحدَّدة وحدها* | The chip shows the words between «»; the saved comment quotes them alone | not run |
| MT-439 | Each type (*ملاحظة*, *سؤال*, *اقتراح*, *خطأ*); with *اقتراح*, change the proposed text; an Arabic body; Ctrl+Enter | Each type in its colour; the proposed text starts as the lines' text, in a monospace box; Ctrl+Enter saves: *حُفظ التعليق على هذا الجهاز.* with *إرسال* in the message bar, a badge on the element, *التعليقات (1)* in the sidebar | not run |
| MT-440 | *إرسال* in the message bar; another comment sent by ⋮ → *إرسال كـ Issue* in the sidebar's list | The first goes as a review comment on the branch's pull request (a commit comment when the branch has none), the second as an Issue with a link to its lines; each comment says where it went, and *فتح على GitHub* opens it; github.com shows both, the Arabic right to left | not run |
| MT-441 | Three comments on the branch, then *إرسال الكل* | *أُرسلت التعليقات (3) مراجعةً واحدة على Pull Request رقم N.*; GitHub shows one review with three comments | not run |
| MT-442 | Disconnect the network; *إرسال الكل*; connect again and F5 | *لا اتصال. تعليقات تنتظر: n، وتُرسل عند التحديث التالي.*; each shows *ينتظر الإرسال*; after the update they are sent | not run |
| MT-443 | Signed out: save a comment and *إرسال*; then sign in and *إرسال* | Signed out: *إرسال التعليقات يحتاج الدخول إلى GitHub (زر الحساب في الأعلى). …* and the comment stays; signed in it is sent | not run |
| MT-444 | On github.com, a review comment on the branch's pull request and a reply to it; F5 in the app | *تعليقات جديدة على GitHub في …: 1* with *عرض*; a badge in GitHub's colour on its lines; the discussion in the sidebar under *على GitHub* | not run |
| MT-445 | Click that badge; *رد*, write, *إرسال* | The pane lists the comments on that element with their authors and dates; the reply goes to the same discussion and shows under it after the next read | not run |
| MT-446 | From the file's history, show an older commit that has a commit comment | Its comments are read when it is shown and drawn on their lines | not run |
| MT-447 | In the sidebar's list, click a comment written on an older version, then a discussion on GitHub | Each opens where it was written: on the branch if its lines did not change since, else on its own version, with the pane open on it | not run |
| MT-448 | *تعديل* on an unsent comment, change its body, *حفظ*; ⋮ → *حذف*, then *تراجع*; *حذف* on a sent one | *عُدّل التعليق.*; *حُذف التعليق.* and the undo brings it back; for a sent one *أُزيل من هذا الجهاز، وهو باقٍ على GitHub.* | not run |
| MT-449 | A comment on a repository not on GitHub (added from a link to another host, or a local folder's file) | The pane's note says it stays on this computer; no *إرسال*; the sidebar shows *التعليقات (n)* and a note that only GitHub's repositories send | not run |
| MT-450 | Close the app with an unsent and a sent comment, and open it again | Both kept with their state; one left in the queue is sent at start when signed in | not run |

## The desktop app: updates in the background (P5.4)

On Windows, from the MSI of the `desktop` job, with a repository of the owner's that can be changed on
GitHub. The check, what it tells and the list it opens were checked by the smoke run and by JVM tests
([report](reports/2026-12-15-p5.4.md)); the notification area and Windows' notifications with a person are
**not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-451 | ⚙ → *التحديث في الخلفية* on | The choices *ساعة*, *3 ساعات*, *6 ساعات*, *12 ساعة*, *يوم*; the note says the app stays in the notification area when its window is closed, and *خروج* in its icon's menu quits it | not run |
| MT-452 | Close the window (✕) | The window hides; an icon (an open book, white on blue) stays in the notification area; a Windows notification says it stays there, once per run | not run |
| MT-453 | Right click the icon: *فتح النافذة*; again: *خروج* | The window comes back in front, as it was; *خروج* quits the app, and no process of it stays in the Task Manager | not run |
| MT-454 | Push a commit to a repository of the app on GitHub; wait for the check (a minute after the start, then each interval), or *التحديث الآن* in the icon's menu | A Windows notification: *تغيّر N في <name>* and *منذ آخر مرة فُتح · +a −r*; with two repositories changed, *مستودعات فيها تغييرات جديدة: 2* and a line for each | not run |
| MT-455 | Click the notification, or double click the icon | The window comes forward; the sidebar shows *ما تغيّر في آخر تحديث* for that repository: its files with their kind and line counts | not run |
| MT-456 | Click a file in that list; Ctrl+click another | It opens as a comparison, *مقارنة مع: قبل التحديث (abc1234)*; the other in a new tab | not run |
| MT-457 | Before opening it, look at the list of repositories and at the repository's root; then click the repository | *جديد: تغيّر N* under its branch and a bold row *جديد: تغيّر N في آخر تحديث* at its root; after the click both lose *جديد* | not run |
| MT-458 | Two pushes, each caught by a check, before the repository is opened | The list holds the files of both: what changed since it was last opened | not run |
| MT-459 | The window open on the repository when a check finds news | The message bar says the same, with *عرض*; the folder's list shows the new files; the file shown stays as it was until opened again | not run |
| MT-460 | The network off during a check, then on | No notification and no error; the next check fetches | not run |
| MT-461 | *التحديث في الخلفية* off, then close the window | The app quits; no icon stays | not run |

## The desktop app: keyboard and mouse (P5.5)

On Windows, from the MSI of the `desktop` job. The table of shortcuts, the link's menu, the widths and
the drag were checked by JVM tests and by the smoke run ([report](reports/2026-12-15-p5.5.md)); the keys with a
person, and the menus as Windows draws them, are **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-462 | F1; also ⚙ → *لوحة المفاتيح والفأرة (F1)* | A dialog lists every action with its keys, left to right, and what the mouse does | not run |
| MT-463 | Click a paragraph in the viewer, then Ctrl+L; click it again, then Ctrl+P, then Ctrl+Shift+F | The cursor goes to the link field; then to the search of the folder, *الأسماء* chosen; then *النص* chosen, even when the sidebar showed the issues | not run |
| MT-464 | With the focus in the viewer, then in the sidebar: Alt+←, Alt+→, Alt+↑, F5, Ctrl+T, Ctrl+Tab, Ctrl+PgDn, Ctrl+Shift+Tab, Ctrl+W | Back, forward, the parent folder, an update; a new tab, the next and the previous tab, the tab closed; the same from both places | not run |
| MT-465 | Ctrl+=, Ctrl+- (and + and - of the number pad), Ctrl+0, with the focus in the viewer | The text grows, shrinks, then returns to 16; ⚙ shows the same size | not run |
| MT-466 | Ctrl+H, Ctrl+Shift+E, Ctrl+S, Ctrl+, | The history pane opens and closes; the tree and the folder's list switch; the export dialog; the settings | not run |
| MT-467 | Select a phrase in the viewer, Ctrl+Shift+N; then Ctrl+Shift+M twice | The note pane opens on the phrase; comment mode starts, then ends | not run |
| MT-468 | In the viewer: Ctrl+F, F3, Escape; in a comparison F7 and Shift+F7 | As before: the find bar, its next match, closed; the next and the previous change | not run |
| MT-469 | Type Arabic and Latin text in the link field and in a comment; Ctrl+C, Ctrl+V and Ctrl+A in them | Typed as pressed; copy, paste and select all work; no shortcut starts while letters are typed | not run |
| MT-470 | Right click a link to a file of the repository in the viewer | A menu at the pointer, its path on top: *فتح*, *فتح في تبويب جديد*, *مقارنة الملف المفتوح به*, *نسخ المسار*; each does what it says | not run |
| MT-471 | Right click a link to a web page; then a link to an issue of the same repository | *فتح في المتصفح* and *نسخ الرابط*; for the issue also *فتح* and *فتح في تبويب جديد*, in the app | not run |
| MT-472 | Ctrl+click a link to a file; middle click another | Each opens in a new tab; a web page opens in the browser | not run |
| MT-473 | Select text in the viewer and right click it; right click empty space in it | Only *نسخ*, which copies it; nothing for empty space (no back, reload or view source) | not run |
| MT-474 | Right click a file and a folder in the folder's list, in the tree and in the search results (names and text) | For a file: *فتح*, *فتح في تبويب جديد*, *مقارنة الملف المفتوح به* (when a file is shown), *نسخ المسار*; for a folder: *فتح* (or *طيّ*) and *نسخ المسار*; a local file also *حذف الملف المحلي…* | not run |
| MT-475 | Right click a repository in the list | *تحديث*, *فتح على GitHub* (for one on GitHub), *نسخ رابط المستودع*, *فتح مجلد النسخة على الجهاز* (the Explorer opens it), *حذف المستودع* | not run |
| MT-476 | Right click a tab; a commit in the history; a file in a pull request's or an update's list; an issue in the list | The tab: *إغلاق التبويب*, *إغلاق التبويبات الأخرى*, *تكرار التبويب*, *نسخ المسار*; the commit: the comparisons, *عرض هذه النسخة*, *نسخ معرّف الـ commit*; the file: *فتح*, *فتح في تبويب جديد*, *نسخ المسار*; the issue: *فتح*, *فتح في تبويب جديد*, *فتح على GitHub*, *نسخ الرابط* | not run |
| MT-477 | Drag the edge between the sidebar and the viewer; then between the viewer and the history, the comment pane and the notes pane | The pointer shows ↔ over it; the pane follows the drag, not narrower or wider than its limits; the viewer keeps room | not run |
| MT-478 | Quit and start the app; resize the window, quit and start; maximize it, quit and start | The widths are as they were left; the window comes back at its size, or maximized | not run |
| MT-479 | The dark theme: open a right-click menu and the link's menu | The menus take the theme's colours | not run |

## The desktop app: the installer (P5.6)

On Windows, from `repo-lens-rtl-<version>.msi` in the artifact `repo-lens-rtl-windows` of the
`desktop` job (and in the release from the next version). The Windows job installs it, runs the app
from it and uninstalls it ([report](reports/2026-12-15-p5.6.md)); a person installing it is **not run**.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-480 | Open the MSI | Windows may warn that it does not know the publisher (SmartScreen: the MSI is not signed): *More info* → *Run anyway*. The installer asks no administrator's consent, offers the folder `%LOCALAPPDATA%\RepoLens RTL`, and finishes | not run |
| MT-481 | Start menu → *RepoLens RTL*; also the shortcut on the desktop | The app starts; the first start takes some seconds to unpack Chromium; the window is right to left | not run |
| MT-482 | Settings → Apps → Installed apps | *RepoLensRTL* with its version; *Uninstall* removes the program and its shortcuts, and leaves the data in `%LOCALAPPDATA%\RepoLensRTL` (the repositories and the account are there after installing again) | not run |
| MT-483 | Install the MSI of a later version over the installed one | One entry in the list, with the new version; the repositories, the tabs and the account are kept | not run (needs two versions) |
| MT-484 | Open a file's history and an issue's page | Dates in Arabic (month names in Arabic) | not run |
| MT-485 | Clone a public repository by its `https` link; sign in to GitHub; clone a private one | All work from the installed program (TLS from its own Java runtime) | not run |
| MT-486 | With the app opened once, `regedit` → `HKEY_CURRENT_USER\Software\RepoLensRTL\ChromiumPolicies` | Four values: `BrowserSignin` 0, `DefaultSearchProviderEnabled` 0, `AIModeSettings` 1, `NetworkPredictionOptions` 2 | not run |
| MT-487 | Optional: Resource Monitor → *Network* (or a firewall's log) while the app starts and opens a file | No connection from the app's processes to an address of Google | not run |

## Back returns to where the page and the list were (P4.27)

On a phone, and the last case on the desktop ([report](reports/2026-12-15-p4.27.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-488 | In a folder with many files, scroll down, open a file near the bottom, then Back | The folder's list where it was, the file's row in view, not the top of the list | not run |
| MT-489 | Open `samples/03-diagrams.md`, scroll far down, follow a link to another file, then Back | Once the diagrams are drawn, the same heading at the top as before the link | not run |
| MT-490 | As MT-489, but scroll the page by hand at once while it is drawn | The page stays where the finger left it; it does not jump back | not run |
| MT-491 | A file's history: scroll down, open a comparison from a version, Back; then a commit's changes and the issues of a repository the same way | Each list where it was, the same row in view | not run |
| MT-492 | Search a folder by name, then by text; scroll the results, open one, Back | The results with the same query, where they were | not run |
| MT-493 | The home screen with many repositories: scroll, open one, Back | The list where it was | not run |
| MT-494 | After Back, Forward; then another tab and back to this one | The file at its place after Forward; each tab's list and page where they were | not run |
| MT-495 | Scroll a folder's list, open a file, close the app from the recent apps, open it, Back | The folder's list where it was before the app was closed | not run |
| MT-496 | Desktop: scroll the sidebar's files in a long folder, open a sub-folder, go up; open a file with diagrams, scroll, follow a link, Alt+← | The folder's files where they were; the file at its place once its diagrams are drawn | not run |

## Open on GitHub where the user is (P4.28)

A repository on GitHub, on a phone, and the last two cases on the desktop ([report](reports/2026-12-15-p4.28.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-497 | Open a folder two levels down, ⋮ → *Open on GitHub* | The browser shows that folder on GitHub, on the branch, not the repository's front page | not run |
| MT-498 | Open a Markdown file, ⋮ → *Open on GitHub*; then a code file opened at a line from the search in files | The Markdown file drawn by GitHub; the code file with its line marked | not run |
| MT-499 | From a file's history, compare a version with the one before it, ⋮ → *Open on GitHub* | The commit's page on GitHub, scrolled to that file | not run |
| MT-500 | Compare two versions far apart (or a version with the tip), ⋮ → *Open on GitHub* | GitHub's comparison of the two, scrolled to the file | not run |
| MT-501 | The history's ⋮ → *Open on GitHub*; a commit's long press → *Open on GitHub*; a commit's changes → the ↗ button | The file's history on GitHub; the commit's page, twice | not run |
| MT-502 | Desktop: a file open, Ctrl+Shift+G; then the ↗ button in the viewer's bar; F1 | The file on GitHub, twice; F1 lists Ctrl+Shift+G | not run |
| MT-503 | Desktop: right click a folder and a file in the sidebar, and a commit in the history | *فتح على GitHub* in each; each opens its page | not run |

## Two inline layouts of a comparison (P4.29)

On a phone, and the last case on the desktop ([report](reports/2026-12-16-p4.29.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-504 | Compare this repository's README with an older commit, inline; ⋮ → *Under the line* | Each changed paragraph shows the old one, then the new one right under it; unchanged paragraphs once | not run |
| MT-505 | Same, a changed list item and a changed table row | The old item, then the new item under it, its unchanged sub-items once; the old row, then the new row under it | not run |
| MT-506 | A changed code fence, under the line; then *In the line* | Under: the old line struck, the new one under it with its changed words; in the line: one line with both | not run |
| MT-507 | *Automatic* on the phone held upright, under the line; turn it sideways on a tablet | Upright: under the line; sideways (wide): side by side; the ⋮ hides the inline choice when *Side by side* is chosen | not run |
| MT-508 | Export the comparison: *Inline, under the line*, then *Inline*, then *Side by side* | Each page in its layout, whatever the page shows | not run |
| MT-509 | Desktop: a comparison, *شكل المقارنة* → *تحت السطر*; the settings; the export's chips | The comparison drawn under the line; the same choice in the settings; the export under the line | not run |

## Every kind of Mermaid diagram (P4.30)

On a phone, and the last case on the desktop ([report](reports/2026-12-16-p4.30.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-510 | Open `samples/12-mermaid.md` | Every diagram drawn (18), none with an error line; the first may take a moment longer | not run |
| MT-511 | In it: the mind map, the architecture diagram, the formula in a diagram | The mind map's branches, the services in their group, the formula drawn in the node and on the arrow | not run |
| MT-512 | Open `samples/03-diagrams.md` | Twenty diagrams drawn, one broken on purpose with the line saying why | not run |
| MT-513 | Both files in the dark theme | The diagrams dark, every name readable: the file tree's names and lines light, the wardley anchor's name, the C4 relations | not run |
| MT-514 | Desktop: `samples/12-mermaid.md`, then a comparison of it with an older commit | Drawn as on the phone; in the comparison the changed diagram is drawn too | not run |

## Charts in Markdown (P4.31)

On a phone, and the last case on the desktop ([report](reports/2026-12-16-p4.31.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-515 | Open `samples/13-charts.md` | 13 charts drawn, the last block broken on purpose with the line saying why; the first chart may take a moment | not run |
| MT-516 | In it: tap a point, a name in a legend, the zoom button then a drag, the reset button | The point's numbers; the series hidden and shown again; zoomed in, then back | not run |
| MT-517 | Drag a finger up over a flat chart, then over the 3D surface; tap *المس لتدوير الرسم* and drag; scroll away and back | The page scrolls over both; after the tap the surface turns; the cover is back | not run |
| MT-518 | The file in the dark theme | The charts' text, axes and grid readable on the dark page | not run |
| MT-519 | ⋮ › Export, then open the file in a browser without the app | The charts are pictures in their places, the 3D surface too | not run |
| MT-520 | Desktop: `samples/13-charts.md`, the buttons above a chart, the 3D surface turned with the mouse | Drawn as on the phone; no cover on the 3D chart; it turns with a drag | not run |

## Display settings, and Settings from every screen (P4.32)

On a phone, and the last case on the desktop ([report](reports/2026-12-16-p4.32.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-521 | Open a file, ⋮ › الإعدادات; change the font size; Back | Settings on the العرض tab; Back returns to the file, drawn at the new size, at the same place | not run |
| MT-522 | From a folder, the history, a commit's changes, the comments, *Add repository* and an issue: ⋮ › الإعدادات, then Back | Each opens Settings and Back returns to it | not run |
| MT-523 | Compare two versions of a file; Settings › العرض › turn off «خط الشطب على المحذوف»; Back | The removed text in its red colour without the line through it; turned on again, the line is back | not run |
| MT-524 | With the strike off, ⋮ › Export, then open the file in a browser | The removed text without the line through it there too | not run |
| MT-525 | Desktop: Ctrl+, › العرض › the strike switch, the line spacing, the tree beside the file; عام | The comparison and the file change at once; عام holds the background updates and the shortcuts | not run |

## The repository's own site, and a path with its repository (P4.33)

On a phone, and the last case on the desktop ([report](reports/2026-12-16-p4.33.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-526 | Add a public repository from gitlab.com; open a folder two levels down, ⋮ | *فتح على GitLab*; it opens that folder on GitLab, on the branch | not run |
| MT-527 | In it, a Markdown file opened at a line from the search in files, ⋮ → *فتح على GitLab*; then a comparison of a version with the one before it | The file's source with its line marked; the commit's page | not run |
| MT-528 | The same with a repository from bitbucket.org and one from codeberg.org | *فتح على Bitbucket* and *فتح على Codeberg*, each opening the folder, the file and the commit there | not run |
| MT-529 | In any repository: ⋮ → *Copy path* on a file, a long press on a file → *Copy path*, then paste | The repository's name first, then the path (`handbook/docs/guide.md`) | not run |
| MT-530 | Desktop: a GitLab repository; the ↗ button in the bar (its tooltip), Ctrl+Shift+G, right click a file → *نسخ المسار* | *فتح على GitLab (Ctrl+Shift+G)*, opening the shown page; the path pasted with the repository's name first | not run |

## The file's menu: icons, groups, and the same names (P4.34)

On a phone in Arabic, and the last case on the desktop ([report](reports/2026-12-16-p4.34.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-531 | Open a Markdown file, ⋮ | Each item with an icon at its far left; groups divided by lines: the view, the file, the notes, the path and links, the repository; *الإعدادات* last | not run |
| MT-532 | Compare two versions of a Markdown file, ⋮ → *عرض فروق النص*, then ⋮ → *عرض المنسّق*; Back | The text diff, then the rendered comparison; Back leaves the comparison (no step for the switch) | not run |
| MT-533 | In the comparison, ⋮ → *شكل المقارنة* (its value under it) → *جنباً إلى جنب* | The menu shows the layouts and a row back; the choice closes it and the comparison is side by side; the next ⋮ opens on the main page | not run |
| MT-534 | ⋮ → *الملاحظات المعروضة* → *السابقة* | The value under the item is *السابقة*; the notes drawn follow it | not run |
| MT-535 | Desktop: a Markdown comparison, *عرض فروق النص* then *عرض المنسّق*; a Markdown file, *عرض المصدر*; Alt+← | Each switches in place; *شكل المقارنة* is hidden for the text diff; Back goes to the place before | not run |

## Movable viewer buttons, and go to a note (P4.35)

On a phone in Arabic, and the last case on the desktop ([report](reports/2026-12-16-p4.35.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-536 | Open a Markdown file of a repository on GitHub; then switch the phone to English and open it again | The comment button at the bottom left both times | not run |
| MT-537 | Drag the comment button to the right, halfway up, and lift; then tap it | It follows the finger and stays where it was left, without comment mode; the tap opens comment mode | not run |
| MT-538 | Open another file; turn the phone; close and open the app | The button at the same place, inside the screen each time | not run |
| MT-539 | With the button on the right, highlight a phrase | *إضافة ملاحظة* above the comment button, both lined up to the right edge; dragging moves them together | not run |
| MT-540 | Add notes on two phrases far apart; ⋮ → *ملاحظات هذا الملف* → *الانتقال إليها* on the lower one | The list closes; the page scrolls until that phrase is in the middle, marked. A note whose text was removed, with *الحالية* shown: no *الانتقال إليها*, *فتح نسختها* instead | not run |
| MT-541 | Desktop: the notes pane of a file with two notes, *الانتقال إليها* on each in turn | The viewer goes to each phrase, marked; the pane stays open | not run |

## Open a saved export (P4.36)

On a phone in Arabic, and the last case on the desktop ([report](reports/2026-12-16-p4.36.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-542 | Open a Markdown file, ⋮ → *تصدير الصفحة* → *حفظ*, pick a folder and save; tap the message *حُفظت الصفحة* (not its button) | The saved page opens in the browser, as exported | not run |
| MT-543 | Export and save again; tap *فتح* on the message | The same | not run |
| MT-544 | Update a repository that has new commits; tap the message *تغيّر … ملفاً في …* itself, then its button *الملفات المتغيّرة* | The tap on the message does nothing; the button opens the changed files | not run |
| MT-545 | Desktop: *تصدير* → save; click the message bar | The page opens in the system's browser; the bar closes | not run |

## Comparison colours, the menu's icons, fewer display settings (P4.37)

On a phone, in English unless said, and the last case on the desktop ([report](reports/2026-12-16-p4.37.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-546 | Dark theme. Compare two versions of a file where a paragraph's inline code changed and a table was added | No black box inside the green: the code shows a light tint over the green, a changed word inside code is green to its edges, the added table's header row is green | not run |
| MT-547 | Open a file; ⋮ | Every item's icon is at the far left, before its text; *Comparison layout* and *Notes shown* have their arrow at the far right | not run |
| MT-548 | The same with the phone in Arabic | Every icon is at the far left, after the text; the arrow is beside the icon | not run |
| MT-549 | Settings → Display | Text (size, line height, theme, direction, wrap, tables), Comparison (layout, inline way, strike), Notes (shown); no history counts, commit numbers, added/removed lines, side lists, diff details nor changes as a tree | not run |
| MT-550 | A repository → a commit → its changed files; tap the tree button, then the list button; leave and open another commit | The list becomes a tree and back; the last choice is kept; the filter's ⋮ has *Expand all* and *Collapse all* only for the tree | not run |
| MT-551 | Desktop: الإعدادات → العرض; then compare two versions | No *تفصيل المقارنة* nor *شجرة الملفات بجانب الملف*; the comparison marks the changed words | not run |

## Two versions of one file, and the comparison's header (P4.38)

On a phone in English, and the last two cases on the desktop ([report](reports/2026-12-16-p4.38.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-552 | A file → History → tap a commit (its changes) → ⋮ | *View old version* and *View new version*, no *View this version*; each opens the file alone at that version. For a commit that added the file only *View new version* | not run |
| MT-553 | Compare two commits a few apart (History → long-press → compare with another); tap the title | Repository; Versions `#n abc → #m def · k commits between`; Old version and New version, each id and title; Path; Author, Date and the newer's whole message | not run |
| MT-554 | History → long-press a commit → *Comparison details*; then the same on the first commit | The same order, the commit with its parent; the first commit says it is compared with the root and has no versions row | not run |
| MT-555 | Desktop: compare two versions from the history; then two different files | *عرض النسخة القديمة* and *عرض النسخة الجديدة* in the bar, each opens its version; for two files *فتح «name»* for each | not run |
| MT-556 | Desktop: click the comparison's title; then right-click a commit in the history → *وصف المقارنة* | A dialog with the details in the same order, its text selectable, *نسخ الوصف* copies it | not run |

## A file's history: a tap compares with the current version (P4.39)

On a phone in English, and the last case on the desktop ([report](reports/2026-12-16-p4.39.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-557 | Open a file changed in several commits → ⋮ → File history | The first row is shaded and tagged *current*; with cumulative counts on, the Σ of each row is against it | not run |
| MT-558 | Tap an older row; back; tap the current row | The file compared from that version to the current one (the title's details say compared with that commit); then what the current row's commit changed | not run |
| MT-559 | Long-press a row → *Make it the reference*; tap a row above it and one below it; ⋮ → *Back to the latest as the reference* | The shade and the tag *reference* move to that row; each tap compares with it, the older as the base; then the first row is *current* again | not run |
| MT-560 | Long-press a row → *Compare this file with another commit…*; tap another row | The banner says *this file*; the result is this file alone between the two versions (not a list of changed files), the older as the base | not run |
| MT-561 | Desktop: open a file, السجلّ; click an older row; right-click a row → *مقارنة هذا الملف مع commit آخر…*, click another | The first row shaded *الحالية*; the click compares with it; the banner, then the file between the two versions | not run |

## The desktop app: history and commits (P5.7)

On Windows ([report](reports/2026-12-16-p5.7.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-562 | A repository → the chip *السجلّ* | Its commits, newest first, each with author, date, id, number, its lines and Σ; ⋮ changes what shows; a shallow copy shows no numbers and says why | not run |
| MT-563 | Click a commit; switch قائمة, شجرة, الـ commit كاملاً; filter Markdown alone; click a changed file, then an unchanged one in the whole tree | The files it changed with totals; the tree with folder sums; every file with the changed marked; the filter's count *يظهر x من y*; a comparison with the parent, then the file at that version | not run |
| MT-564 | Click the title of a commit's files; then back | The comparison's details (range, both sides, the newer's message); back returns to the log | not run |
| MT-565 | Right-click a commit → *مقارنة مع commit آخر…*, click an older one; right-click → *اجعله مرجع الأعداد التراكمية* | The files changed between the two with *بينهما N commits*; the chosen row shaded *المرجع* and Σ counted to it | not run |
| MT-566 | Right-click a folder in the files list → *سجلّ المجلد*; the history button beside the path | The commits that touched that folder only; at the root, the repository's | not run |

## The desktop app: repositories (P5.8)

On Windows ([report](reports/2026-12-16-p5.8.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-567 | Paste a link → the options button beside *استنساخ* → a branch and *استنساخ سطحي* | The repository with that branch alone, marked *سطحي*; its log has one commit and says why there are no numbers | not run |
| MT-568 | Click the branch under a fully cloned repository's name; choose another | Its branches; after the choice the files, the log and the counts are of that branch, and a message says so | not run |
| MT-569 | The order button in the header: each order, then the same one again | The repositories (and folders) by the date added, the last opening, the name; the same choice reverses the order | not run |
| MT-570 | *مجلد جديد…*; a repository's menu → *نقل إلى «…»*, *إخراج من «…»*, *نقل إلى مجلد جديد…*; a folder's menu → rename, remove | The folder with its count and new changes, opened in place; the moves; a name already taken refused; a removed folder's repositories back on top | not run |
| MT-571 | A repository's menu → *تفاصيل التخزين* | The place, the git copy's size and file count, the local files if any, the total, the branch, the kind of clone; *نسخ الوصف* copies them | not run |
| MT-572 | Clone a large repository and press *إلغاء*; then *تحديث الكل*, and *إلغاء* during it | The clone stops with *أُلغي استنساخ …* and nothing is left; *يُحدَّث i من n* then one message, or *أُلغي التحديث بعد …* | not run |

## The desktop app: the open file (P5.9)

On Windows ([report](reports/2026-12-16-p5.9.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-573 | Open a file → *مقارنة مع…*: the last read, a branch, a commit of its history; then from the comparison choose another | The file compared with each; the base's name under the title; from the comparison the base changes without a new step back | not run |
| MT-574 | The direction button → *من اليسار لليمين*, then *تلقائي*; a file with `dir: rtl` in its front matter | The file redrawn left to right, alone; back to the default; the front-matter file says *محدَّد في الملف* and does not change | not run |
| MT-575 | Hold the mouse on a table's cell → make a column wider; open another file and come back | The column keeps its width in that file | not run |
| MT-576 | Settings → العرض → *بمضاعف للصفحة* → − and + | The factor from ×1.25 to ×3; a wide table drawn at that width | not run |
| MT-577 | Click a folder in the path bar; right-click a part | The folder in the sidebar's list; the path up to it, with the repository's name, in the clipboard | not run |
| MT-578 | A link to a missing heading; right-click a file in the list → *مقارنة بملف آخر…*, click another | *العنوان غير موجود: #…*; the two files compared, the first as the newer side | not run |

## The details of a title, and the history button (P4.40)

On a phone and on Windows ([report](reports/2026-12-16-p4.40.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-579 | Open two versions of one file compared → tap the title | No *Compared with…* line; *Compared versions* first, then *Repository*, *Path*, *Old version*, *New version*, *Author*, *Date*, *Message of the newer* | not run |
| MT-580 | Open a file of a repository → tap the title | *Repository*, *Path*, *Commit* with the long id and the short one in brackets, *Number on the branch*, *Author*, *Date*, *Message* | not run |
| MT-581 | In the top bar of a file and of a comparison: the history icon; ⋮ → *Direction* → *Left to right*; a local file | *History* where the direction was, opening the file's history; the direction's page with the three choices, the file redrawn; no *History* for the local file nor in ⋮ | not run |
| MT-582 | On Windows: a comparison's and a file's details (a click on the title); the viewer bar | The same order as MT-579 and MT-580 without the line above; *السجلّ* before the direction's button | not run |

## The name RepoLens RTL

On a phone and on Windows ([ADR-0011](../adr/0011-app-name.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-583 | Install the APK of 0.3.3 over 0.3.2 | It updates the installed app (no second icon); *RepoLens RTL* under the icon and in the recent apps; the repositories, notes and account are there | not run |
| MT-584 | Install `repo-lens-rtl-0.3.3.msi` over the installed 0.3.2 | One entry in *Installed apps*, *RepoLensRTL* 0.3.3; *RepoLens RTL* in the Start menu and on the window; `%LOCALAPPDATA%\Docs RTL Reader` gone; the repositories and the account kept | not run |

## Every name RepoLens (P4.41)

On a phone and on Windows ([report](reports/2026-12-17-p4.41.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-585 | With 0.3.3 installed, install the APK of this build | A second *RepoLens RTL* beside the first, with no repositories (a new app, `io.github.ehabshweiki.repolens`); uninstalling 0.3.3 leaves it | not run |
| MT-586 | On Windows, install the MSI of this build over 0.3.3 | One *RepoLensRTL* in *Installed apps*; the app starts empty, its data in `%LOCALAPPDATA%\RepoLensRTL`; `%LOCALAPPDATA%\DocsRtlReader` still there, to be deleted by hand | not run |

## The details of two files compared (P4.42)

On a phone and on Windows ([report](reports/2026-12-17-p4.42.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-587 | Compare a file with another file at an older version (*Compare with another file*, then a version from its history), and tap the comparison's title | *Compared files* `old → new` with the range and the commits between; then the repository; *Old file* and *New file*, each a path with its version under it; then the newer commit's author, date and *Message of the newer* | not run |
| MT-588 | Compare a local file with a file of the repository, and tap the title | *New file* (or *Old file*) shows *local* under its path; the author, date and *Message* are those of the other side's commit; no range | not run |

## Accounts on several sites (P4.43)

On a phone and on Windows, with the owner's own tokens ([report](reports/2026-12-17-p4.43.md),
[ADR-0013](../adr/0013-accounts-on-several-sites.md)). A token is never written in a report or given to a session.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-589 | Settings -> *Accounts* -> *Add account* -> *GitLab*; *Create a token* (scopes `read_user, read_api, read_repository`), paste it, *Add account* | The account shows `login · gitlab.com`; *Add repository* lists its projects; a private one clones and updates | not run |
| MT-590 | *Add account* -> *Bitbucket*: the Atlassian email and an API token with `read:user:bitbucket, read:workspace:bitbucket, read:repository:bitbucket` | The account is added; its repositories are listed by workspace (or a message says the list failed); a private repository clones by its link | not run |
| MT-591 | *Add account* -> *Codeberg* with a token (`read:user, read:repository`) | The account is added; a private repository clones and updates | not run |
| MT-592 | *GitLab (own server)* or *Gitea / Forgejo (own server)*: write `http://…`, then the `https` address (with a port if it has one) | `http` is refused (*Write the server's https address*); `https` adds an account labelled with the host and port | not run |
| MT-593 | Add two GitHub accounts (the short code for one, a token for the other); in *Add repository* choose each account above the list | Both accounts are listed; each shows its own repositories; a repository cloned from the second is bound to it (*Account* in its menu) | not run |
| MT-594 | With two accounts on one site, paste a private repository's link in *Add repository* | An account picker under the link; with none chosen the app asks to choose (*choose one of your accounts on … when adding it*); with one chosen the repository clones and is bound to it | not run |
| MT-595 | A repository's menu -> *Account* | Only accounts on that repository's server, and *No account (public)*; choosing another one updates with it | not run |
| MT-596 | After adding an account, with repositories on its site and no account | *N repositories on this site have no account. Use … for them?*; *Use it* binds them | not run |
| MT-597 | Revoke a token on its site, then *Update* the repository | The account shows *Signed out* and its note; its repositories keep it; *Sign in* with a new token, and the update works again with the same binding | not run |
| MT-598 | *Remove* an account and confirm | Its token is deleted; its repositories show no account; a private one's update asks for an account | not run |
| MT-599 | Write a comment on a repository with no GitHub account, then *Send* in *Comments* | A banner names the repository and opens the account choice; after choosing, the comment is sent by that account | not run |
| MT-600 | Two repositories bound to two GitHub accounts: send a comment from each | On GitHub each comment is written by its own repository's account | not run |
| MT-601 | Desktop: the accounts button at the top -> *Add account* on each site (as MT-589 - MT-593); select an account and clone one of its repositories | The window lists the accounts with their sites, a signed-out mark, and the selected account's repositories; the clone is bound to it | not run |
| MT-602 | Desktop: right-click a repository -> *Account*; clone a link of a site with two accounts; look at `%LOCALAPPDATA%\RepoLensRTL\accounts` | The repository's account changes; *Clone* waits for an account to be chosen; one `.bin` file per account, with no token readable in it | not run |

## The update keeps the app and its data (P4.44)

On a phone with 0.3.3 and on Windows with 0.3.3's MSI ([report](reports/2026-12-17-p4.44.md), [ADR-0014](../adr/0014-update-in-place.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-603 | With 0.3.3 installed and signed in to GitHub, install the new APK | Android offers *Update*, not a new app; the repositories, notes, comments and read marks are there; Settings -> *Accounts* shows the GitHub account, and a private repository updates without a new sign-in | not run |
| MT-604 | Look at an account signed in with *Sign in with GitHub* | No *This classic token has no "repo" scope* line; a pasted classic token without *repo* still shows it | not run |
| MT-605 | On Windows with 0.3.3's data in `%LOCALAPPDATA%\\DocsRtlReader`, install the new MSI and start it | The repositories, notes and the GitHub account are there; `DocsRtlReader` is gone and `RepoLensRTL` holds the data | not run |

## What changed only where it does not show (P4.45)

On a phone and on Windows ([report](reports/2026-12-17-p4.45.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-606 | Open the commit *records: the repository is now repo-lens-rtl* (`7973cc1`) and open `docs/releases/0.3.3.md` from its changes | No colour, dot or stop on the paragraphs whose links changed; the line *Nothing shown changed: only link addresses or line breaks did*; a tap on a link opens `repo-lens-rtl` | not run |
| MT-607 | In the same commit open `CHANGELOG.md` | The added *Records* section is marked as added; nothing else | not run |

## Repositories by account, and their link shared (P4.46)

On a phone and on Windows, with two accounts or more and a public repository ([report](reports/2026-12-17-p4.46.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-608 | Open the home screen (the sidebar on Windows) | The repositories of each account together under a coloured line with its name; *Without an account* last | not run |
| MT-609 | Choose each order, twice | Inside each group the chosen order; the groups by account name, by when the account was added, or by the repository opened last; the arrow turns them all | not run |
| MT-610 | Untick *Group by account*, the first item of the sort menu | One list with no lines, in the chosen order; tick it again and the groups come back | not run |
| MT-611 | From a repository's menu choose *Share repository link* (on Windows: each button of its window) | The share sheet with the repository's page on its site; on Windows the link copied, copied as `[name](link)`, or a new mail with it | not run |

## A repository renamed on its site is followed (P4.47)

On a phone and on Windows ([report](reports/2026-12-17-p4.47.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-612 | With this project's repository added under its old link (`…/docs-rtl-reader-android`), update it | A message: *Ehab-Shweiki/docs-rtl-reader-android is now Ehab-Shweiki/repo-lens-rtl*; the card shows `repo-lens-rtl` and the new link; its comments, notes and folder are as they were | not run |
| MT-613 | Update it again the same day, then open *Open on GitHub* | No second question to the site and no message; the page opened is `…/repo-lens-rtl` | not run |

## A choice of language (P4.48)

On a phone and on Windows ([report](reports/2026-12-17-p4.48.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-614 | On a phone set to Arabic, open *Settings*, *Language*, *English* | The screen comes back in English, left to right; *As the device* brings Arabic back; a background-update notification is in the chosen language | not run |
| MT-615 | On Windows open *الإعدادات*, *اللغة*, *English* | The window, its menus, dialogs, the tray menu and the viewer's buttons turn English at once, left to right; *العربية* brings it all back | not run |

## Windows fixes after the first look (P5.10)

On Windows ([report](reports/2026-12-17-p5.10.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-616 | Dark theme, no repository: start the app | The page beside the sidebar is dark from the start, with *أضف مستودعاً…* in it; never white | not run |
| MT-617 | Add a private repository of the account; press *إلغاء* during the clone, then add it again and let it finish | *أُلغي* at once and no repository added; the second clone opens its folder | not run |
| MT-618 | Right-click the tray icon in Arabic and in English; close the window with X | A readable menu in the language (*فتح النافذة*, *التحديث الآن*, *خروج*), right to left in Arabic; the notice at the bottom right, its Arabic on the right | not run |
| MT-619 | Install the MSI by double-click | A page asks about the desktop shortcut and the Start menu's; the chosen ones are made | not run |
| MT-620 | Open the filter of the repositories, a file's menu and the settings while a file is shown | Each over the page; the rest of the window stays; the page back as it was when it closes | not run |
| MT-621 | Comment mode: click a paragraph, then Ctrl+click two more; highlight a phrase, *ملاحظة*, then Ctrl+highlight another | The three in one comment (a second Ctrl+click takes one out); both phrases in the note | not run |
| MT-622 | The mouse's back and forward buttons in the page and in the sidebar; a middle click on a tab; a click on the strip of changes beside the scroll bar | Back and forward; the tab closed; the page at the change nearest the click | not run |

## The history of a note (P4.49)

Android and Windows ([report](reports/2026-12-18-p4.49.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-623 | Write a note, edit its text twice (on two versions of the file), then open it | *First written on* the first version; its text now and, by default, the one before it with its version; *Show 1 earlier texts* shows the first | not run |
| MT-624 | Settings, Display, *History of each note*: *Latest*, then *Last few* with 1 and 3 | Only the text now; then the text now with 1, then with all 3 earlier | not run |
| MT-625 | On a note whose paragraph changed in a later commit: *Changes to the text it is on* | *When written* with the old text, then *Changed* with the commit and the new text; a commit that changed another paragraph is not listed; a tap opens the file at that commit | not run |

## Versions of local files (P4.50)

Android and Windows ([report](reports/2026-12-18-p4.50.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-626 | Add a local `notes.md`, then add another file named `notes.md` to the same folder | One `notes.md` with the new text, not `notes (2).md`; *Version 2 added* and its versions list version 1 | not run |
| MT-627 | In the versions: *With current* on version 1, then *Swap sides*, then *With next* after adding a third | A comparison of two files, *notes.md · v1* as the base; swapped; version 1 with version 2 | not run |
| MT-628 | Add the same content again as a new version, then delete the file | *The same as the current version: nothing added*; deleting removes the file and its versions | not run |

## A file opened from outside the app (P4.51)

Android and Windows ([report](reports/2026-12-18-p4.51.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-629 | Download a `.md` file in the browser, open it from the downloads or the file manager and choose RepoLens | It opens in the viewer, *Opened from outside the app* under its name; *View source* and the direction work | not run |
| MT-630 | Open the same file again after changing it, then the History button | A new tab with the new text; *Version 1* in its versions, compared *with the current* | not run |
| MT-631 | *Save to repository…*, choose a repository and a folder; then share a text without a link with the app | The file opens in the repository's folder with the *Local* badge; the shared text opens as *shared <date>.md* | not run |
| MT-632 | Windows: install the MSI, right-click a `.md`, *Open with*, RepoLens RTL; again while the app runs | The file opens in the app; the second time in the same window, in a new tab, with no second window | not run |
| MT-633 | Windows: drag a `.md` onto the sidebar, then onto the viewer; *Open a file…* in the top bar | Each opens in a new tab; the viewer does not navigate to the file; the top bar lists the opened files | not run |

## Notes through GitHub (P4.52)

Android and Windows, with a GitHub account that may write gists ([report](reports/2026-12-18-p4.52.md), [how](../notes-sync.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-634 | Add a GitHub token with the `gist` scope (or Gists: Read and write); Settings -> *Notes*; a passphrase of 10 characters or more; *Turn on sync* | *Sync is on: a secret gist was made*; on gist.github.com a secret gist *RepoLens RTL: encrypted notes* with `repolens-notes.json`, `README.md` and one `notes-….enc` per repository, all ciphertext | not run |
| MT-635 | On Windows (or a second phone) add the same repository and account; *Notes*, a wrong passphrase, then the right one | The wrong one is refused and nothing changes; with the right one the notes of that repository appear on the same phrases | not run |
| MT-636 | Edit a note on one device, delete another, wait half a minute (or *Sync now*); then *Sync now* on the other | The edit and the deletion arrive; an edit made on both before syncing keeps the other text in the note's history | not run |
| MT-637 | *Share a repository's notes* -> *Share…* next to a repository; send the link to another account or device without an account; there *Others' notes* -> paste -> *Add* | *Added N notes by <name>*; in that repository's files the notes show with the writer's name and cannot be edited or deleted | not run |
| MT-638 | Change a shared note and sync; *Refresh* on the reader; then the switch beside the link, *Remove*; then *Stop sharing* and *Refresh* on another reader | The change arrives; the switch hides and shows the notes, *Remove* removes them; after stopping: *The link no longer works* | not run |
| MT-639 | The owner adds *Account permissions -> Gists: Read and write* to the GitHub App; a user signed in with GitHub accepts it, then turns on sync | Before: *The account may not write gists*; after: sync works | not run |

## A note's commits by their number; a cut text shown whole (P4.53)

Android and Windows, a repository cloned with its whole history ([report](reports/2026-12-29-p4.53.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-640 | Write a note on a file, then open the notes; edit the note after a new commit changed the file | *First written on abc1234 #n*, with the same number History gives that commit; the earlier text and the changes to the text carry their numbers too | not run |
| MT-641 | Android: History ⋮ -> turn the commit numbers off, then open the notes; then a repository added as a shallow clone | The ids alone, without `#n`, in both | not run |
| MT-642 | A note on a long sentence, and a comment on a long paragraph; tap the quoted text that ends with *…*; tap it again; tap a short quote that is not cut | The whole text, then folded back; the short one does nothing. The same for a long writer's name and the first-written line on a narrow phone | not run |
| MT-643 | Windows: the notes pane, *Changes to the text it is on*; click a change's commit, then a date and message cut by *…* | The commit opens the file on it; the date and message open whole and fold on a second click; the pointer is a hand only over a text that opens | not run |

## The phone's top bar never runs into Back (P4.54)

Android, a phone about 360dp wide (most phones held upright), with a few repositories, a folder and an unsent comment ([report](reports/2026-12-29-p4.54.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-644 | Open a repository, go back to the home screen (Back shows), then Back and Forward again so Forward shows too | Back, Forward, the title's start, the sort button, refresh and ⋮ and the tabs, none over another; in ⋮: comments with the unsent count, opened files, new folder, settings; a count on ⋮ itself | not run |
| MT-645 | Open a folder of the home screen; then turn the phone to landscape | In ⋮: rename, remove, settings (and what did not fit); in landscape every button on the bar as before | not run |
| MT-646 | A repository's folder with Back and Forward; the viewer of a Markdown file; a comparison of two versions | The folder: search, filter and ⋮ with refresh and history at its top. The viewer: find, history and ⋮ with compare. A comparison: ↑, ↓ (and the change's number when it fits) and ⋮ with History | not run |
| MT-647 | The same in Arabic, and an opened file (from outside the app) and its versions compared | The same buttons from the other side, none over Back; the opened file's save and delete in ⋮ when they do not fit | not run |

## Adding files to the repository on GitHub (P4.55)

Android and Windows, a repository of yours on GitHub with its GitHub account, the GitHub App given **Contents: Read and write** (or a token with it), and a second account that may only read ([report](reports/2026-12-30-p4.55.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-648 | In a folder, *Add local files…* and pick two files; choose *A pull request*, keep the message, *Open a pull request* | The dialog opens after adding, *On this device only* first; then *Pull request #n opened* with *Open*. On GitHub: a branch `repolens/…`, one commit with both files, the pull request into the branch listing them. The local copies stay | not run |
| MT-649 | Open a local file -> ⋮ -> *Send to GitHub…*; choose *A commit on main*, keep *Remove the local copies…* | *Committed to main*, then the copy refreshes: the file is in git (no *Local* badge), the local copy gone; the open tab shows the git file | not run |
| MT-650 | Protect main on GitHub; open the dialog again. Then change a file on GitHub that is also a local file here, without refreshing, and send it as a commit (main unprotected) | Protected: the commit greyed out, *main is protected*. Changed on the site: *Changed on GitHub since the last refresh*, with *Refresh*; nothing written over it | not run |
| MT-651 | With the read-only account, and with an account lacking Contents: Read and write | Read-only: both options greyed out, *The account may not write in this repository*. Missing permission: *The account may not write files here* with how to grant it | not run |
| MT-652 | The same on Windows (the cloud button, right-click *Send to GitHub…*), and in English and Arabic | The same dialog and messages; a repository outside GitHub shows no cloud button and keeps its files on the device | not run |

## A pull request from a fork and files to a gist (P4.56)

Android and Windows, a public repository of someone else on GitHub that the account may only read, a classic token with `public_repo` and `gist`, the GitHub App with **Contents: Read and write** and **Gists: Read and write**, and a repository of yours ([report](reports/2026-12-30-p4.56.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-653 | With the classic token and no fork yet: in the other person's repository *Add local files…*, pick two files, choose *A pull request from a fork*, send | Without write access only the fork and the gist are offered, the note saying a fork is made when sending; then *Fork … created, and pull request #n opened from it* with *Open*. On GitHub: the fork, a branch `repolens/…` with one commit of both files on the repository's head, the pull request into its branch | not run |
| MT-654 | Signed in with the GitHub App, in a repository with no fork of the account: send from a fork | *GitHub did not create a fork for this sign-in*, naming administration=write, with *Fork on GitHub*: it opens the fork page. Fork there, and if the App is not on all repositories, send again: *The account may not write in its fork* with the account settings | not run |
| MT-655 | Install the App on the fork, send again (the App not installed on the upstream) | *The files are on the branch … and GitHub did not open the pull request for this sign-in*, with *Open*: GitHub's comparison page, where *Create pull request* opens it. With a fork behind the repository, only the files sent show in the comparison | not run |
| MT-656 | In your repository, add a text file, a picture and an empty file; *Send local files to GitHub…* -> *A gist on GitHub* | The picture greyed out *not text*, the empty file *empty*; the description *Local files of owner/name (RepoLens RTL)*; *Public gist* unticked, with the secret note. *Files sent to the gist: 1* with *Open*: a secret gist, the file named `docs∕a.md` for `docs/a.md` | not run |
| MT-657 | Edit the local file and send it to the gist again | The dialog shows the gist's link with *Copy link* and *This gist is secret*, no public choice; the same gist updated, its earlier revision on GitHub; the local copy stays | not run |
| MT-658 | Delete the gist on GitHub and send again; then remove the repository from the app and add it again | *The earlier gist was not found for this account, so a new gist holds the files*; after removing the repository, the next send makes a new gist again (the old one stays on GitHub) | not run |
| MT-659 | The same on Windows (the cloud button, right-click *Send to GitHub…*), and in English and Arabic | The same destinations and messages, the fork page, the settings and the comparison page opening in the browser | not run |

## The Windows app starts (P5.11)

Windows, with 0.3.5 installed (it stops with *Failed to launch JVM*), and the MSI built by this commit or the next release ([report](reports/2027-01-02-p5.11.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-660 | Install the new MSI over 0.3.5 and open RepoLens RTL from the Start menu | The window opens, with the repositories, notes and accounts that were there (the data stays in `%LOCALAPPDATA%\RepoLensRTL`); no *Failed to launch JVM* | not run |
| MT-661 | With notes through GitHub turned on, change a note and sync (Settings -> Notes) | The gist is updated (its PATCH goes through `java.net.http`): no error, and the note reaches the other device | not run |
| MT-662 | If the app still stops: read the window it shows | A window in Arabic and English with the error and the path of `startup-error.txt` in `%LOCALAPPDATA%\RepoLensRTL`, and no launcher message after it; that file is what to send | not run |

## The desktop app: what the phone had alone (P5.12)

Windows, the MSI of this commit or the next release, with a repository of several commits and folders, a GitHub account, and a local file ([report](reports/2027-01-02-p5.12.md)). MT-673 is on Android.

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-663 | From a file's history open an older version, then click a link in it to another file of the repository; then a link to a file added later | The other file opens in the same older version; the later one shows *Not found in this version: path* and the view stays | not run |
| MT-664 | Click a link that names lines (`file.md#L3-L5`); a link to a local file; open two `.md` files together from Explorer and click a link from one to the other | The file opens at line 3 with 3 - 5 marked; the local file opens; the other opened file opens, not a file of a repository | not run |
| MT-665 | Files bar -> the filter button -> *Markdown*; look at the folders, the tree, a name search and a text search; then *Custom* with `kt` | Folders with no Markdown inside and other files are hidden everywhere, the button is tinted; with `kt` only folders with `.kt` files and those files show | not run |
| MT-666 | The trash icon of a repository with a comment not sent; *Cancel*; again and *Delete*. The same from its right-click menu | A question names the repository and says its unsent comment will be deleted too; *Cancel* keeps it; *Delete* removes it | not run |
| MT-667 | A folder's menu -> *Update this folder's repositories* | Only the repositories in that folder are updated, with the usual message | not run |
| MT-668 | A file's history -> the options button: change the count, turn line counts and commit numbers off and on | The list follows each choice; each commit shows its own + and - and those since the current version | not run |
| MT-669 | Right-click an older commit -> *Use as reference*; click a newer one; then *Reset reference to current*. Then *Changes in this commit* and *Browse commit tree* on a commit | The reference is marked and the counts are counted to it; the click compares the two; reset returns to the current; the commit's changes and its whole tree open | not run |
| MT-670 | Open a local file of a repository with a GitHub account: *Send to GitHub…*; then *Delete…* -> *Cancel*, then *Delete* | The sending dialog opens for that file; the question says it is not in git; *Delete* removes it and closes its tabs | not run |
| MT-671 | On a repository file, click *Copy file link* and paste it in a browser | *File link copied.*; the link opens the file at the version shown on GitHub | not run |
| MT-672 | The notes menu -> *Notes on GitHub…*; with no GitHub account, then with one; write a note with sync off and on; turn off commit numbers | Settings opens on *Notes*; without an account *Accounts…* opens the accounts; the composer says *On this device only…* or *Synced, encrypted…*; the notes lose their numbers | not run |
| MT-673 | Android and Windows: Accounts -> add GitHub -> with a token -> *Create a token*. On Android, a link inside an older version of a local file | GitHub's fine-grained token page, named RepoLens RTL, with Contents, Pull requests, Issues and Gists on *Read and write*; the link opens its file (in the branch, or the local file) | not run |

## A clone from the accounts window (P5.13)

Windows, the MSI of this commit or the next release, signed in to GitHub with a private repository ([report](reports/2027-01-02-p5.13.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-674 | Accounts -> the account's list -> *Add* on a private repository | The window closes, the bar counts to 100%, then says *Opening …*, then the repository opens with its README | not run |
| MT-675 | The same with a large repository; *Cancel* while it counts, and again while it says *Opening …* | The bar goes at once and *Cloning … was cancelled* shows; the repository is not in the list; adding it again works | not run |
| MT-676 | *Update all*, then close the repositories panel (or narrow the window) while it runs; press F5 on a repository | The update ends with its message, and the bar does not stay | not run |

## Colour themes (P4.57)

Android 12 or later, and Windows ([report](reports/2027-01-02-p4.57.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-677 | Android: Settings -> *Colours* -> each circle, in light and in dark; then *Device* | The bars, buttons, chips and the document's links take each palette at once; *Paper* gives the document and the screens a warm page; *Device* returns to the wallpaper's colours | not run |
| MT-678 | Windows: Settings -> *Colours* -> each circle, with a document open, in light and in dark | The same palettes as on the phone, the window's buttons and the tab in the palette's colour; no lilac anywhere | not run |
| MT-679 | Both: close and open the app again; change *Theme* to *Dark* with *Paper* chosen | The chosen colours stay; *Paper* in dark is a dark brown page with light text | not run |

## Import a folder (P4.58)

Android, and Windows ([report](reports/2027-01-02-p4.58.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-680 | Android: Add -> *Choose a folder* -> a folder of Markdown files in Documents; open a file; edit it in another app, then *Update* | The repository opens with the folder's files and *Folder: Documents/…* under its name; after the edit *Update* says one file changed, and *changed since you read it* shows the change | not run |
| MT-681 | Android: import a folder that holds a git repository (cloned by another app, such as Termux or MGit), with an `origin` on GitHub; commit in it, then *Update* | Its branches and commits are shown, *Open on GitHub* works; the new commit comes with *Update*; uncommitted files are not shown | not run |
| MT-682 | Windows: import a folder from the folder button, another by dragging it onto the window, and a third by pasting its path (copied with quotes from Explorer) in the link field | The three are added and opened; the same folder a second time says it is already imported | not run |
| MT-683 | Both: move or delete an imported folder (or take back its permission in Android's settings), then *Update*; then remove the repository | A message says the folder is missing or can't be read, and the copy stays; removing it leaves the folder itself untouched | not run |

## The Windows app in Tauri (P6.1)

Windows ([report](reports/2027-01-02-p6.1.md)).

| Id | Do | Expect | Last run |
| --- | --- | --- | --- |
| MT-684 | Install `repo-lens-rtl-<version>.exe` from the release (SmartScreen: *More info* -> *Run anyway*), start *RepoLens RTL* from the Start menu, *Open folder* -> a folder holding a git repository with an Arabic README | No administrator asked for; the README of the last commit is drawn right to left, with its images; the bar shows the folder's name, branch and commit | not run |
| MT-685 | In the same window: *English*, then *Dark*, then each colour in the list; close and start it again | The bar turns left to right and its words change; the Arabic file stays right to left; dark and each palette colour the bar and the links; after the restart the same choice and the same folder come back | not run |
| MT-686 | With 0.3.6 installed and used (repositories, notes, an account), install `repo-lens-rtl-classic-<version>.msi` | *RepoLens RTL Classic* replaces 0.3.6 (one entry in *Installed apps*), its Start menu entry and window title say *Classic*, and the repositories, notes and account are all there | not run |
| MT-687 | Remove *RepoLens RTL* from *Installed apps* (leave *Delete the application data* unticked), then check *RepoLens RTL Classic* still starts | The Tauri app is gone from `%LOCALAPPDATA%\\RepoLens RTL`; the Classic app and its data are untouched | not run |
