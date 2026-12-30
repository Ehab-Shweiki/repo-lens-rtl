[↑ ADRs](README.md) · [Root](../../README.md)

# ADR-0017 - Without push rights, files go to a pull request from the account's own fork; and any account can send a repository's local files to one gist of its own

Status: accepted (2026-12-30, with [P4.56](../roadmap/phase-4-polish.md#p456)). Completes
[ADR-0016](0016-adding-files-through-the-git-data-api.md), which left both out.

After [P4.55](../roadmap/phase-4-polish.md#p455) the owner asked for the two destinations still missing: a
pull request from a fork, for repositories the account may only read, and sending local files to a gist (the
"outside container" on GitHub they named first).

## Context

- ADR-0016 writes with the Git Data API and needs push rights. Most repositories a reader follows are other
  people's, and GitHub's own answer for them is a fork and a pull request from it.
- Creating a fork through the API (`POST /repos/{o}/{r}/forks`) needs **Administration: write** for a
  GitHub App or a fine-grained token (from GitHub's own permission data). A classic token with `repo` or
  `public_repo` may do it. A GitHub App acts only on the repositories it is installed on, so opening a pull
  request in someone else's repository is usually refused for it.
- In a fork network GitHub keeps the objects together, so a commit in the fork can sit on the upstream's
  current head even when the fork is behind. GitHub's own "edit a file you cannot write" works this way.
- A gist has no folders: a file name cannot hold `/`. GitHub cuts a gist file's text above 1 MB when reading
  it, and refuses empty files. Since P4.52 gists already hold the encrypted notes, through `GitHubApi`.

## Decision

| What | How |
| --- | --- |
| When it is offered | Only when `GET /repos/o/r` says `permissions.push` is false. The pull request and the direct commit are then not shown; *A pull request from a fork* takes their place |
| Finding the fork | `GET /user` for the login, then `GET /repos/{login}/{name}` (a fork whose `parent` or `source` is the repository). If that is not it, the repository's forks are listed and the one owned by the login is used (a fork renamed, or named `name-1` because the name was taken) |
| No fork yet | `POST forks`. The app does **not** ask for Administration: when GitHub refuses (403, 404 or 422), the message names what GitHub asked for, and its action opens `https://github.com/{o}/{r}/fork`; after forking there, sending again finds the fork |
| A fork just made | GitHub builds it in the background, so the first blob is retried on 404 or 409 after 1, 2, 3, 5, 8, 10, 10, 10 and 10 seconds (about a minute), then *not ready yet* |
| Writing | Blobs, a tree on the **upstream** head's tree, and a commit whose parent is the **upstream** head, all in the fork, then a new branch `repolens/…` in the fork. No fork sync is needed, and the pull request shows only the files sent |
| The pull request | `POST pulls` on the repository with `head: "{login}:{branch}"` and `maintainer_can_modify: true`. If GitHub refuses it for this sign-in (403, 404 or 422), the branch stays in the fork and the app offers the comparison page `…/compare/{base}...{login}:{branch}?expand=1` (or `{login}:{fork}:{branch}` for a fork with another name), where the pull request opens on the site |
| A fork it may not write | Answered before anything is sent when GitHub says `push: false` for the fork, or on the first 403 or 404 in the fork. The message says how: install the GitHub App on the fork too (or on all repositories), add the fork to a fine-grained token, or a classic `repo` or `public_repo` scope |
| A gist per repository | One gist per repository in the app holds its local files, without a commit. Each later send updates the same gist (GitHub keeps every revision): files sent replace their earlier text, new ones are added, others stay |
| Gist file names | Each `/` in the path becomes `∕` (U+2215), the same every time, so the same file is updated |
| Gist contents | Text only: valid UTF-8, no NUL byte, not blank, at most 1,000,000 bytes. Other files are greyed out in the dialog with the reason, and refused by the core too |
| Secret or public | Secret by default; public can be chosen only when the gist is created. The description is prefilled (*Local files of owner/name (RepoLens RTL)*) and can be changed each time |
| Where the gist is remembered | `gist-targets.json` beside the app's state (Android's files folder; the desktop's data folder): repository id, gist id, owner, link, public, description, paths sent. Removing the repository forgets it; the gist itself stays on GitHub |
| A gist gone or of another account | GitHub answers 404 to an update by anyone but the owner, and for a deleted gist: a new gist is made, and the message says so |
| Local copies | They stay after both, as after a pull request in ADR-0016 |
| Where it is shared | Core: `RepoUpload` (`FORK_PULL_REQUEST`), `GitHubApi.forkOf`, `createFork`, `createPull(…, maintainerCanModify)`, `saveGist`; `GistUpload`, `GistNames`, `GistTargets`. Android and Windows only draw the same dialog |

## Consequences

- A reader can propose files to any public repository from the phone or from Windows, with the same
  dialog. With a classic token the whole way is in the app. With the GitHub App the usual way is: fork once
  on GitHub, the app writes the branch in the fork, and the pull request opens from the comparison page.
- The app asks for no new permission. Gists: Read and write (P4.52) covers the gist; Contents: Read and write
  (P4.55) covers writing in the fork.
- Nothing is written in the repository itself: the fork holds the branch, and the upstream is only read.
- Sending to a gist needs no write access to the repository at all, so it is offered for every repository on
  GitHub with a GitHub account.
- Not covered yet: GitLab and Gitea (merge requests from forks there), and binary files in a gist.
- The fake GitHub forks with `git clone --bare --shared`, so the fork sees the upstream's objects as GitHub's
  network does, and opens pull requests from `owner:branch` heads. A fork can be made "not ready" for a
  number of writes, and fork creation can be refused with the permission GitHub names.

## Alternatives

| Alternative | Why not |
| --- | --- |
| Ask for Administration: write so the app can fork | it lets the app change or delete the user's repositories, far more than adding files needs. Forking once on GitHub's page costs one tap |
| Sync the fork's branch first (`merge-upstream`), then commit on it | it changes the fork's branch, fails when the fork's branch diverged, and is not needed: the commit sits on the upstream head directly |
| Only the comparison page, never `POST pulls` | with a classic token the pull request opens in the app. The page is kept for when GitHub refuses it |
| A new gist each send | the files of one repository would scatter over many gists; one gist with revisions keeps their history |
| Binary files in a gist, base64 inside a text file | it is not readable on GitHub and needs decoding by hand. A pull request or a commit carries binary files |
| Folders as one file per folder, or a zip | a gist shows files flat; `∕` keeps the path readable and the name stable |
