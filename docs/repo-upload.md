[↑ docs](README.md) · [Root](../README.md)

# Adding files to the repository on GitHub

> Since [P4.55](roadmap/phase-4-polish.md#p455): local files can go to the repository itself, as a **pull
> request** or a **commit** on its branch, in one commit for all the files chosen. Why it was built this way:
> [ADR-0016](adr/0016-adding-files-through-the-git-data-api.md).

## Where it is

| Where | Android | Windows |
| --- | --- | --- |
| Right after adding files (*Add local files…*, or *Save to a repository…* for an opened file) | the dialog opens by itself, with *On this device only* first | the same |
| Later, for the local files of a repository | the folder's ⋮ -> *Send local files to GitHub…* | the cloud button beside *Add local files…* |
| One local file | its ⋮ -> *Send to GitHub…* | right-click on it -> *Send to GitHub…* |

The dialog appears only for a repository on GitHub that has a GitHub account. Other repositories keep their
local files on the device, as before.

## The dialog

| Part | What it does |
| --- | --- |
| Files | every local file of the repository, those you started from already ticked |
| *On this device only* | after adding files: nothing is sent, as before |
| *A pull request* | a new branch with the files, reviewed before they join the branch. The local copies stay |
| *A commit on <branch>* | straight into the branch. Then the copy is refreshed, and the local copies whose content is now in the branch are removed (untick to keep them; their earlier versions go with them) |
| Commit message | proposed from the files (*Add a.md*, *Add 3 files*); for a pull request it is also its title |

Options GitHub does not allow for the account are greyed out, with the reason under them: no write access, or a
protected branch (a pull request only).

## When it is refused

| Message | Why, and what to do |
| --- | --- |
| *Changed on GitHub since the last refresh* | someone changed the same file on GitHub after your last refresh. Nothing was written over it: refresh, look, and send again |
| *GitHub did not move the branch* | the branch moved meanwhile, or it is protected: refresh, or open a pull request |
| *The files are already on <branch> as they are* | nothing differs, so no commit is made |
| *The account may not write files here* | the account lacks **Contents: Read and write**. GitHub App: its owner adds it ([github-app.md](github-app.md#giving-an-existing-github-app-contents-read-and-write-p455)), then you accept it on GitHub. Fine-grained token: Repository permissions -> Contents: Read and write ([github-token.md](github-token.md)). Classic token: the `repo` scope |
| *GitHub did not find the repository for writing* | the account may only read it. A pull request from a fork is not supported yet |

## Not yet

A pull request from a fork, GitLab and Gitea, and sending to a gist instead of the repository.
