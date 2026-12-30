[↑ Root](../README.md)

# docs

> Everything written about the project that spans more than one folder: where it
> stands, the plan, the decisions and the evidence.

## Contents

| Item | Purpose |
| --- | --- |
| [progress.md](progress.md) | **Where the project is**: current step, what works today, what was verified and how, what waits for the owner |
| [progress-log.ar.md](progress-log.ar.md) | **Every commit summarised in Arabic**: what was done, why, the evidence (newest first) |
| [roadmap/](roadmap/README.md) | Phases, steps, status, per-step log |
| [architecture.md](architecture.md) | The parts (`web`, `core`, `app`, `desktop`, `buildSrc`), how they connect, the main flows |
| [adr/](adr/README.md) | Architecture Decision Records: why things are the way they are |
| [conventions.md](conventions.md) | Project profile: commands, step ids, definition of done, git rules |
| [testing/](testing/README.md) | Test strategy, the [manual test guide](testing/manual.md) and the [test report of every commit](testing/reports/README.md) |
| [releases/](releases/README.md) | How a version is published with its APK, and the release notes of each version |
| [github-app.md](github-app.md) | The GitHub App behind *Sign in with GitHub*: what the owner registers once, what a user does |
| [github-token.md](github-token.md) | How to create the personal access token the app asks for, and what each permission is for |
| [notes-sync.md](notes-sync.md) | Notes through GitHub: syncing them between your devices and showing a repository's notes to others, allowing gists, what is encrypted |
| [repo-upload.md](repo-upload.md) | Adding files to the repository on GitHub: a pull request or a commit, where the dialog is, what is refused and why, the Contents permission |
| [session-memory.md](session-memory.md) | What AI sessions must remember from the conversations with the owner (loaded by [CLAUDE.md](../CLAUDE.md)) |

The list of changes per version is in the [changelog](../CHANGELOG.md).

## Reading order for a newcomer

1. [Root README](../README.md) (Arabic) -> 2. [progress](progress.md) ->
3. [architecture](architecture.md) -> 4. [roadmap](roadmap/README.md) ->
5. [conventions](conventions.md) -> 6. the [manual test guide](testing/manual.md).
