[↑ docs](../README.md) · [Root](../../README.md)

# Architecture Decision Records

> Why things are the way they are. One file per decision; a decision that changes gets
> a new record that names the one it replaces.

| ADR | Decision | Status |
| --- | --- | --- |
| [0001](0001-native-shell-webview-viewer.md) | Native Kotlin shell, the document rendered in a WebView by the extension's TypeScript core | accepted |
| [0002](0002-jgit-bare-clones.md) | JGit 6 over bare clones, made to run on Android 8 - 12 by a build-time rewrite | accepted |
| [0003](0003-copied-viewer-core.md) | The viewer core is copied from the VS Code extension, not shared as a package | accepted |
| [0004](0004-github-token-auth.md) | GitHub access with a personal access token, encrypted with the Android Keystore | accepted; [0006](0006-github-app-sign-in.md) adds a first way before it; [0013](0013-accounts-on-several-sites.md) makes it one account among others |
| [0005](0005-comment-targets.md) | A comment goes to GitHub as a pull request review comment, a commit comment or an issue | accepted |
| [0006](0006-github-app-sign-in.md) | Sign in with a GitHub App over the device flow: no secret in the app, short-lived tokens, only the installed repositories; the pasted token stays as the second way | accepted; [0013](0013-accounts-on-several-sites.md) makes it one account among others |
| [0007](0007-windows-desktop-is-a-target.md) | Windows desktop is a target: from phase 4 on, logic goes in `core`, platform services sit behind interfaces, every touch action has a mouse and keyboard way | accepted |
| [0008](0008-application-id.md) | The application id and package `io.github.ehabshweiki.docsreader`: the owner's GitHub account name, not the repository's; what changing it costs | accepted; the id is `io.github.ehabshweiki.repolens` since [0012](0012-every-name.md) |
| [0009](0009-desktop-compose-and-jcef.md) | The desktop app: Compose for desktop over `core`, the same viewer in an embedded Chromium (JCEF) with its files inside the build, served from an intercepted origin; always `--no-first-run` | accepted |
| [0010](0010-charts-plotly-partial-bundles.md) | Charts in Markdown: a ```` ```plotly ```` block of JSON (data, not code), drawn by Plotly's 2D and 3D partial bundles shipped in the app and loaded only for a document with a chart; its cloud buttons removed; preferred to the full Plotly, ECharts and Vega-Lite | accepted |
| [0011](0011-app-name.md) | The app's name: RepoLens RTL (`repo-lens-rtl`) for what a person sees and downloads; the application id, the signing keys, the MSI's upgrade id, the desktop's data folder and the GitHub App stay | accepted; [0012](0012-every-name.md) renames what it kept |
| [0012](0012-every-name.md) | Every identifier takes the name RepoLens: the application id and packages `io.github.ehabshweiki.repolens`, a new sideload key, the desktop's data folder and Chromium's policy key; the data starts again; the MSI's upgrade id, the GitHub App and the repository's name are kept | accepted; [0014](0014-update-in-place.md) brings back Android's first id and key |
| [0013](0013-accounts-on-several-sites.md) | Accounts on several sites (GitHub, GitLab, Bitbucket, Codeberg and Gitea), several on one site; each repository bound to one account that serves it, never another; a token sent only to its own server, each in its own encrypted file | accepted |
| [0014](0014-update-in-place.md) | The first application id (`io.github.ehabshweiki.docsreader`) and sideload key come back, so the next APK updates 0.3.3 in place; 0.3.3's GitHub sign-in becomes an account, and the desktop's old data folder is moved | accepted |
| [0015](0015-notes-through-github.md) | Notes go through secret gists in the user's GitHub account, encrypted on the device (AES-256-GCM): one gist per account syncs the user's devices under a key from a passphrase; one gist per shared repository is read by others through a link that carries its key after `#`; no commit, no server | accepted |
| [0016](0016-adding-files-through-the-git-data-api.md) | Files are added to a GitHub repository with one commit through the Git Data API (blobs, a tree on the branch's tree, a commit), no clone or push: a pull request on a new branch by default, a direct commit without force when the account may push and the branch is not protected; a file changed on the site since the last fetch is refused; Contents: Read and write | accepted; [0017](0017-fork-pull-requests-and-a-gist-per-repository.md) adds the fork and the gist |
| [0017](0017-fork-pull-requests-and-a-gist-per-repository.md) | Without push rights, a pull request from the account's own fork: found by name or in the forks list, created when GitHub allows it (no Administration permission asked; otherwise GitHub's fork page), the commit on the upstream head, the comparison page when GitHub will not open the pull request; any account can send a repository's local text files to one gist of its own, secret by default, updated by each send | accepted |
| [0018](0018-a-native-windows-app-in-rust-with-tauri.md) | The next Windows app is native: Rust with Tauri 2 over WebView2 (the system's Chromium, not one shipped with the app), the same viewer in `web/`, the screens in TypeScript, git through `gix` or `git2`; the same data folder, the tokens through DPAPI, the MSI's upgrade code kept, so it installs over the Compose app; preferred to C# with WinUI 3 or WPF and WebView2, and to Avalonia | **accepted** 2027-01-02; P6.1 in progress |

Template: context (what forced a choice), decision, consequences, alternatives that
were weighed.
