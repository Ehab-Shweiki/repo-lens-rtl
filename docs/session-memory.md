[↑ docs](README.md) · [Root](../README.md)

# Session memory

> What an AI session must know from earlier conversations with the owner, and what
> this environment taught. Loaded by [CLAUDE.md](../CLAUDE.md). Facts about the project
> itself live in their own documents; this page holds only what is written nowhere else.

## The owner's decisions

| Topic | Decision |
| --- | --- |
| Technology | The best-performing option: native Kotlin with a WebView for the viewer ([ADR-0001](adr/0001-native-shell-webview-viewer.md)) |
| Viewer code | Copied from the VS Code extension `markdown-rtl-diff`, not shared ([ADR-0003](adr/0003-copied-viewer-core.md)) |
| Hosts | Any git host for reading. Accounts on GitHub, GitLab, Bitbucket, Codeberg and Gitea, several on one site, one account per repository, "with full safety and without the accounts mixing" (asked 2026-12-17, [ADR-0013](adr/0013-accounts-on-several-sites.md)); comments, issues and pull requests stay GitHub's |
| Sign-in | First a **personal access token** ([ADR-0004](adr/0004-github-token-auth.md)). After trying the app (2026-12-06): connect **directly to GitHub after giving permission, in a safer way, "as the Claude app does"**, then ask which repository; keep cloning from any link. Built as a GitHub App over the device flow, the token kept as the second way ([ADR-0006](adr/0006-github-app-sign-in.md)) |
| Comment types | The proposed set is enough; **fewer options and shorter forms are preferred** ([ADR-0005](adr/0005-comment-targets.md)) |
| Distribution | An APK is enough for now; keep the way to Google Play open (bundle built by CI, separate signing key) |
| Phase order | As in the [roadmap](roadmap/README.md); private repositories came with phase 3 |
| Records | Progress is documented the way the owner's BimPlatformServices project does it: steps, one commit per step, an Arabic log, test reports, a README that is kept current |

## The owner's preferences

- Replies in Modern Standard Arabic.
- No pull request unless asked. Work is pushed to the branch the session was given.
- Honest reports: what was not tested is said plainly.
- The owner reports in a few words ("it works excellently", "steps 2-5 not done"): record
  exactly that, and do not read more into it.
- **The Arabic text addresses the owner without gender**: no masculine or feminine
  forms of the verb or pronoun for the reader (write «طُلب» or «كان الطلب», not «طلبتَ»).
- **The emulator is not used** (owner, 2026-12-14: it takes time and fails at times): the
  device cases are written and marked *not run*, and the viewer is checked in a browser.
- **Viewer and app polish asked during phase 5** is a P4.x step, recorded in
  [phase 4](roadmap/phase-4-polish.md), and built before the next phase-5 step.
- **The owner reads the Android app in English** (the labels the owner quotes are the English ones):
  "left" and "right" in a request are the physical sides, in English as in Arabic.
- **The Windows app is tried once** (owner, 2026-12-15): P5.3 - P5.6 are built and checked
  in CI before the owner runs it, the sign-in to GitHub included.

## Lessons about this environment

- **Emulator.** There is no hardware acceleration. Android 9
  (`system-images;android-28;default;x86_64`) boots in about two minutes with
  `ANDROID_I_WANT_MY_TCG=yes` and `-accel off`; Android 14 is too slow to drive. Stop
  the Gradle daemon before starting the emulator: both together run out of memory.
- **Network from the emulator.** No internet. The host is `10.0.2.2`; serve a
  repository with `git daemon` and clone over `git://`
  ([testing - on a device](testing/README.md#on-a-device)).
- **Driving the emulator's screen.** In software rendering, typing with `adb shell
  input text` into a field inside a dialog freezes the display (restart the emulator).
  Fill the *Add repository* dialog with a share intent; type long text in two halves;
  a snackbar with a button stays 10 seconds, so take the screenshot within 5.
- **Driving the emulator, more.** `uiautomator dump` often fails while the keyboard is
  open: tap by coordinates there. A cold start needs 30 to 50 seconds before the viewer
  and the comment marks are drawn; a screenshot taken earlier looks like a bug.
- **The viewer page** can be driven without Android:
  [viewer check](testing/README.md#viewer-check).
- **GitHub without GitHub.** Phase 3 is verified against the
  [fake GitHub](testing/README.md#fake-github); extend it with each API the app starts
  to call. What only the real GitHub can show goes to the owner's list in
  [progress](progress.md#waits-for-the-owner).
- **Maven Central** answers 429 at times: retry the Gradle command after a pause.
- **docs.github.com** is not reachable from here; a web search limited to that site
  works for checking an API.
- **Old Android text layout** (9) does not support the isolate characters U+2068/2069;
  mixed-direction labels are joined with LRM/RLM marks (`joinParts`).
- **Compose** `ModalBottomSheet` does not grow when its content arrives later: give the
  content a fixed height.
- **Compose** `Scaffold` hands its content the bar insets as padding but does not mark
  them consumed: `imePadding()` inside then adds the navigation bar a second time.
  `ScreenScaffold` calls `consumeWindowInsets`.
- **Compose crash that no test here catches.** A composable call (`stringResource`)
  made conditionally inside the *argument* of another composable, behind `?:`, crashed
  the app in `LayoutNode.insertAt` when the condition flipped. Compute such texts in
  statements before the element. To find the place of a crash inside Compose, put
  `Composer.setDiagnosticStackTraceEnabled(true)` in `onCreate` for one debug run: the
  log then names the composable. **Tap every button of a new screen on the emulator**,
  the automated suites do not run the Compose screens.
- **WebView** `scrollIntoView` also scrolls sideways on wide content (code lines);
  scroll vertically with `window.scrollBy`.
- **R8** does not report calls to Java APIs missing on old Android versions: run the
  [API scan](testing/README.md#api-level-scan) after a dependency changes.
- **Driving the emulator, stale dumps.** A failed `uiautomator dump` leaves the
  previous file in place: delete it before each dump, or the next taps go to a screen
  that is no longer there (two *Back* presses too many left the app). `adb shell input
  text` drops characters of a long string on the slow emulator: type a token in chunks
  of 8 and count the dots before *Sign in*.
- **Network on the emulator** is cut and restored with `adb shell svc wifi disable|enable`
  and `svc data disable|enable`; that fires the app's network callback.
- **Mixed-direction labels again.** An Arabic string that starts with a Latin word
  ("Issue رقم 1") gets a left-to-right base direction and reads scrambled: start the
  string with U+200F.
- **The fake's log** is ASCII unless Java is started with `-Dstdout.encoding=UTF-8`;
  Arabic then shows as `?` although the data is intact.
- **GitHub facts used for sending** (from its documentation; the real service has not
  been called): a commit comment is placed by `position`, the line index in the file's
  patch counted from the line under the first `@@`; a review comment on lines outside
  the pull request's diff is refused with 422; a refusal of a fine-grained token names
  the needed permission in `X-Accepted-GitHub-Permissions`.
- **GitHub facts used for reading** (from its documentation and from memory of its
  answers; the real service has not been called): a review comment carries
  `original_commit_id` + `original_line` (where it was written) and `commit_id` +
  `line` (where it is now; `line` is null once outdated), `side` (`LEFT` is the old
  file), `in_reply_to_id` on replies; a reply is posted to
  `pulls/{n}/comments/{id}/replies` and must name the first comment of the discussion;
  a commit comment carries `path` and `position`, and commit comments have no
  discussions.
- **The emulator's system can die** under load ("Can't find service: window" from
  `dumpsys`, `screencap` hangs): restart it; the app's data survives. An intent sent
  before the app has drawn is lost: wait for `Displayed …MainActivity` in logcat.
- **Running the device tests uninstalls the app**: do the manual cases first.
- **GitHub facts used for the sign-in** (read from the source of GitHub's documentation,
  `raw.githubusercontent.com/github/docs/main/content/apps/...`, which is reachable when
  docs.github.com is not): the device flow of a GitHub App needs no client secret; a
  refresh needs none either "unless ... generated using the device flow" is the
  exception stated for `client_secret`; errors come back as HTTP 200 with an `error`
  field; `slow_down` adds 5 seconds and returns the new `interval`; a used refresh
  token and its access token stop working. Not found there: the fields of the token
  answer for a GitHub App, the git user name for such a token, whether the
  registration form demands a callback URL. The REST pages in that repository are
  stubs (the endpoint text is generated elsewhere).
- **The GitHub App is registered** by the owner (2026-12-08, slug `docs-rtl-reader`,
  [github-app.md](github-app.md)); its client id and slug are in `gradle.properties`
  (both public). The tests still run the sign-in against the fake (`--client fake-client`).
- **`adb shell input text` drops characters** of a long string on the slow emulator:
  type a token in parts of about 13 characters and check the count of dots.
- **`uiautomator dump` fails while a progress spinner turns** ("could not get idle
  state"): tap by coordinates taken from an earlier dump.
- **`adb shell am start --es <key> "two words"`** passes only the first word as the
  extra (the device's shell splits it again) and takes the next as the intent's data:
  share a link with no space in the text, or quote twice.
- **The device tests need `sample.git` behind the git daemon**; when the daemon serves
  the fake's folder instead, pass
  `-Pandroid.testInstrumentationRunnerArguments.repoUrl=git://10.0.2.2/team/handbook.git`.
- **A failed task stops a multi-task Gradle run**: `assembleRelease bundleRelease
  lintDebug` listed with `connectedDebugAndroidTest` may never run. Run the device
  tests as a separate command and read each result.
- The answers of `/user/installations` and `/user/installations/{id}/repositories`,
  written from memory, worked on the real GitHub: the owner listed the account's
  repositories after a sign-in (2026-12-09).
- **Releases are the owner's to publish.** This session type cannot create, edit or
  delete a release (GitHub answers 403) and cannot download an Actions artifact (the
  storage host is not reachable). The path is `tools/release-check.sh`, the notes in
  `docs/releases/<version>.md`, and the owner runs the *release* workflow
  ([docs/releases/README.md](releases/README.md)). Events made with the workflow's own
  token start no other workflow, so the tag it creates does not run a second build.
- **Windows desktop is a target** (owner, 2026-12-10): build each step so the move is
  cheap, by the rules of [ADR-0007](adr/0007-windows-desktop-is-a-target.md): logic in
  `core`, interfaces for platform services, a mouse and keyboard way for every touch
  action, and a *Desktop* line in each report.
- **APK files made in a session go to the owner in the chat** (owner, 2026-12-10, "attach
  the apk files here too if you made them"): build the signed release, check its
  signature and send it with `SendUserFile`.
- **Maven Central refuses this kind of session** at times (404 with `retry-after`): a Gradle
  init script in `~/.gradle/init.d` (never in the repository) puts Google's mirror
  `https://maven-central.storage-download.googleapis.com/maven2/` in its place. Two Gradle
  daemons at once (another repository's too) run out of memory: stop the other first.
- **A property of the view model declared after `init`** is still null while `init` runs, and
  `viewModelScope.launch` starts at once on the main thread: a coroutine started in `init`
  that reads it crashes the app at start, and no test here sees it. Declare what `init` uses
  above it.
- **TaskLens** ([its repository](https://github.com/Ehab-Shweiki/task-lens)) is the owner's task
  app; RepoLens RTL reports reading time to it by the activity record of its contract: on
  the phone to its provider (P4.53), on the desktop into `activity/<device>-reader.jsonl`
  of its private data repository on GitHub (P4.54, its ADR-0005). A change of the record
  or of the channel is made there first. The fake GitHub answers `contents` and
  `git/blobs`; a session never writes to the owner's repositories on the real GitHub.
