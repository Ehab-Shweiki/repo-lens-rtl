[↑ docs](README.md) · [Root](../README.md)

# Adding files to the repository on GitHub

> Since [P4.55](roadmap/phase-4-polish.md#p455): local files can go to the repository itself, as a **pull
> request** or a **commit** on its branch, in one commit for all the files chosen. Since
> [P4.56](roadmap/phase-4-polish.md#p456): without write access, as a **pull request from the account's
> fork**; and, for any repository, to a **gist** of the account outside the repository. Why it was built this
> way: [ADR-0016](adr/0016-adding-files-through-the-git-data-api.md),
> [ADR-0017](adr/0017-fork-pull-requests-and-a-gist-per-repository.md).

## Where it is

| Where | Android | Windows |
| --- | --- | --- |
| Right after adding files (*Add local files…*, or *Save to a repository…* for an opened file) | the dialog opens by itself, with *On this device only* first | the same |
| Later, for the local files of a repository | the folder's ⋮ -> *Send local files to GitHub…* | the cloud button beside *Add local files…* |
| One local file | its ⋮ -> *Send to GitHub…* | right-click on it, or above it when it is open -> *Send to GitHub…* |

The dialog appears only for a repository on GitHub that has a GitHub account. Other repositories keep their
local files on the device, as before.

## The dialog

| Part | What it does |
| --- | --- |
| Files | every local file of the repository, those you started from already ticked |
| *On this device only* | after adding files: nothing is sent, as before |
| *A pull request* | a new branch with the files, reviewed before they join the branch. The local copies stay |
| *A commit on <branch>* | straight into the branch. Then the copy is refreshed, and the local copies whose content is now in the branch are removed (untick to keep them; their earlier versions go with them) |
| *A pull request from a fork* | shown instead of the two above when the account may not write in the repository: a new branch in the account's fork, and from it a pull request to the branch. The note names the fork, or says one is made when sending |
| *A gist on GitHub (outside the repository)* | the files go to one gist of the account for this repository, without a commit; each later send updates it. Text files only: the others are greyed out with the reason (*not text*, *empty*, *over 1 MB*, *not UTF-8 text*) |
| Commit message | proposed from the files (*Add a.md*, *Add 3 files*); for a pull request it is also its title |
| Gist description | for a gist: prefilled with *Local files of owner/name (RepoLens RTL)*, or the gist's earlier description |
| *Public gist* | the first time only: secret by default (not listed or searchable, readable by anyone with its link). Once the gist exists the dialog shows its link with *Copy link*, and whether it is public or secret |

Options GitHub does not allow for the account are greyed out, with the reason under them: a protected branch
(a pull request only). Without write access the fork takes the place of the pull request and the commit.

## A pull request from a fork (P4.56)

| Step | What happens |
| --- | --- |
| The fork | the account's fork of the repository is used, even under another name (`name-1`). Without one, GitHub is asked to make it. If GitHub refuses (a GitHub App or a fine-grained token cannot fork for the app), the message names what GitHub asked for, and *Fork on GitHub* opens the repository's fork page: fork there, then send again |
| A new fork | GitHub builds it in the background: the app waits for it for about a minute |
| The commit | in the fork, on top of the repository's current branch head, so a fork that is behind needs no sync, and the pull request shows only the files sent |
| The pull request | opened in the repository from `login:branch`, and its owners may edit the branch. If GitHub refuses it for this sign-in (the usual case for the GitHub App, which is not installed on other people's repositories), the branch stays in the fork and *Open* shows GitHub's comparison page, where *Create pull request* opens it |

## A gist (P4.56)

One gist per repository holds its local files. Each `/` in a path becomes `∕`, so `docs/a.md` is the gist
file `docs∕a.md`, the same every time. A later send changes the files sent and adds new ones; the others stay,
and GitHub keeps every revision of the gist. The local copies stay on the device. The message after sending
offers *Open*. If the gist was deleted, or belongs to another account, a new one is made and the message
says so. Removing the repository from the app forgets which gist it had; the gist stays on GitHub.

## When it is refused

| Message | Why, and what to do |
| --- | --- |
| *Changed on GitHub since the last refresh* | someone changed the same file on GitHub after your last refresh. Nothing was written over it: refresh, look, and send again |
| *GitHub did not move the branch* | the branch moved meanwhile, or it is protected: refresh, or open a pull request |
| *The files are already on <branch> as they are* | nothing differs, so no commit is made |
| *The account may not write files here* | the account lacks **Contents: Read and write**. GitHub App: its owner adds it ([github-app.md](github-app.md#giving-an-existing-github-app-contents-read-and-write-p455)), then you accept it on GitHub. Fine-grained token: Repository permissions -> Contents: Read and write ([github-token.md](github-token.md)). Classic token: the `repo` scope |
| *GitHub did not find the repository for writing* | the account may only read it: a pull request from the account's fork is offered instead |
| *GitHub did not create a fork for this sign-in* | see the fork steps above: *Fork on GitHub*, then send again |
| *The account may not write in its fork* | GitHub App: install it on the fork too, or on all repositories, with **Contents: Read and write** ([github-app.md](github-app.md#a-pull-request-from-a-fork-and-a-gist-p456)). Fine-grained token: add the fork to its repositories with the same permission. Classic token: the `repo` or `public_repo` scope |
| *The new fork is not ready yet* | GitHub is still building it: send again in a minute |
| *GitHub did not open the pull request for this sign-in* | the files are on the branch in the fork: *Open* shows the comparison page, where the pull request opens on GitHub |
| *A gist holds text only* | the file is binary, empty, over 1 MB, or not UTF-8 text: send it in a pull request or a commit |
| *GitHub asks for the permission: gists=write* | the account may not write gists: as for [notes through GitHub](notes-sync.md#allowing-gists) |

## Not yet

GitLab and Gitea (a merge request, or from a fork there), and binary files in a gist.
