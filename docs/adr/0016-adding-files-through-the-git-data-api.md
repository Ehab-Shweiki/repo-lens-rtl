[↑ ADRs](README.md) · [Root](../../README.md)

# ADR-0016 - Files are added to a repository with one commit through GitHub's Git Data API: a pull request by default, a direct commit when allowed

Status: accepted (2026-12-30, with [P4.55](../roadmap/phase-4-polish.md#p455)). The fork and the gist it
left out: [ADR-0017](0017-fork-pull-requests-and-a-gist-per-repository.md) (P4.56).

The owner asked how files added to a repository could go further than the device: kept locally, put in an
outside container on GitHub, sent as a pull request to the same repository, or committed to it. They then
asked to build the pull request and the direct commit first.

## Context

Since [P4.16](../roadmap/phase-4-polish.md#p416) a file added by hand stays beside the copy, outside git
(*local files*). Since [P4.51](../roadmap/phase-4-polish.md#p451) a file opened from outside the app can be
saved into a repository the same way. Five constraints applied:

- The copy on the device is a **bare clone used only for reading**: there is no working tree, no index, and
  no push anywhere in the app. Writing through git would mean a working tree, merges and conflict handling on
  a phone.
- The repository is often someone else's: what is written must be easy to review, or to refuse.
- Nothing seen by the user may be overwritten without them seeing the change first.
- The same code runs on Android and on Windows.
- The GitHub account is already there (ADR-0006, ADR-0013), and so is the REST client (`GitHubApi`).

## Decision

| What | How |
| --- | --- |
| The way to write | GitHub's **Git Data API**, no clone and no push: one blob per file (`POST git/blobs`, base64, so any file type), one tree on top of the branch's tree (`POST git/trees` with `base_tree`), **one commit** for all the files (`POST git/commits`, parent = the branch head) |
| Pull request (the default) | A new branch `repolens/<first file>-<UTC time>` at that commit (`POST git/refs`; a taken name gets `-2`, `-3`…), then a pull request into the branch (`POST pulls`). The owner reviews the diff on GitHub |
| Direct commit | The branch is moved to the commit **without force** (`PATCH git/refs/heads/<b>`, `force: false`). A branch that moved meanwhile, or a protected one, is refused by GitHub, and the app says so |
| What is allowed | Asked before sending: `GET /repos/o/r` (`permissions.push`) and `GET branches/<b>` (`protected`). Without push rights neither is offered (a pull request from a fork is not supported yet). A protected branch offers the pull request only |
| Nothing written over unseen work | The app sends the branch head it last fetched and the blob id it saw for each file. If the branch moved, each file is checked on the site (`GET contents/<path>?ref=`); a file changed there is refused (*changed on the site*), and the user refreshes first |
| Nothing to send | A tree equal to the branch's tree is refused before any commit is made |
| After a commit | The copy is refreshed. On request, the local copies are removed, but **only those whose bytes are now in the branch exactly**; a copy changed meanwhile stays |
| After a pull request | The local copies stay until the pull request is merged and the copy refreshed |
| Permission | The GitHub App and the fine-grained token need **Contents: Read and write** (it was Read-only). Without it GitHub answers 403 with the permission it wants, and the app says how to grant it. Everything else still works with Read-only |
| Where it is shared | Core: `RepoUpload`, `UploadNames`, `LocalUpload`. Android and Windows only draw the same dialog |

## Consequences

- Adding files works the same for a phone and for Windows, with no working tree, no merge and no push code.
- One commit per send, with a message the user can change (*Add a.md*, *Add 3 files*, *Add and update 2 files*).
- Only what GitHub already lets the account write can be written: the app never widens that.
- The app's GitHub App asks for one more permission. Owners of installations accept it once; until then
  only sending is refused.
- Not covered yet: a pull request from a fork (no push rights), GitLab and Gitea, and the gist "container"
  the owner also named. Each can reuse `UploadNames` and the dialog. The fork and the gist came with
  [ADR-0017](0017-fork-pull-requests-and-a-gist-per-repository.md).
- The fake GitHub in the tests writes into a real git repository through `git hash-object`, `update-index`,
  `commit-tree` and `update-ref`, so each test reads back what was sent with a clone and a fetch.

## Alternatives

| Alternative | Why not |
| --- | --- |
| A working tree on the device, `git commit` and `git push` with JGit | the copy is bare and read-only by design; a push needs a merge when the branch moved, and conflict handling on a phone. The API refuses a branch that moved instead |
| The Contents API (`PUT contents/<path>`), one call per file | one commit per file, and a branch moved between files leaves half the files sent. The Git Data API makes one commit for all |
| A direct commit as the default | it changes the branch for everyone at once, often in someone else's repository. The pull request is the safer default; the commit is one tap away when it is allowed |
| Keeping the local copies after a commit | the same path would then show twice, from git and from the device. They are removed only when the branch has the same bytes, and the user can untick it |
