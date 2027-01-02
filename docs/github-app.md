[↑ docs](README.md) · [Root](../README.md)

# The GitHub App behind "Sign in with GitHub"

> What the owner registers once on github.com so that the app can offer *Sign in with
> GitHub*, and what a user sees. Why this way: [ADR-0006](adr/0006-github-app-sign-in.md).
> The other way to sign in, a pasted token: [github-token.md](github-token.md).

## Register the GitHub App (the owner, once)

On github.com: Settings -> Developer settings -> GitHub Apps -> **New GitHub App**
(`https://github.com/settings/apps/new`).

| Field | Value |
| --- | --- |
| GitHub App name | for example `Docs RTL Reader` (must be free on GitHub; it becomes the address `github.com/apps/docs-rtl-reader`, and the last part is the **slug**) |
| Homepage URL | the repository's address |
| Callback URL | leave empty; if the form insists, repeat the homepage address (the device flow never uses it) |
| Expire user authorization tokens | keep **checked** |
| Request user authorization (OAuth) during installation | leave unchecked |
| **Enable Device Flow** | **check** |
| Webhook -> Active | **uncheck** |
| Repository permissions | **Contents**: Read and write, to [add files to the repository](repo-upload.md) by a pull request or a commit (P4.55; Read-only is enough for everything else) · **Pull requests**: Read and write · **Issues**: Read and write (Metadata: Read-only is added by GitHub) |
| Account permissions | **Gists**: Read and write, for [notes through GitHub](notes-sync.md) (P4.52). Without it everything else works, and sync says the permission is missing |
| Where can this GitHub App be installed? | *Only on this account* if you alone use the app; *Any account* if other people will read their own repositories with it |

After *Create GitHub App*, the app's page shows the **Client ID** (it starts with
`Iv`). Do **not** generate a client secret: the app has no use for one.

Then give the two values to the build, in [`gradle.properties`](../gradle.properties):

```
githubAppClientId=Iv23...
githubAppSlug=docs-rtl-reader
```

Both are public (the client id is sent in the clear to anyone who signs in), so they
are committed. With them empty the app offers the pasted token only.

## Adding the Gists permission to an existing GitHub App (P4.52)

Notes through GitHub ([notes-sync.md](notes-sync.md)) write secret gists with the signed-in account. On the
app's page, `https://github.com/settings/apps/docs-rtl-reader/permissions`, open **Account permissions**,
set **Gists** to **Read and write**, and choose *Save changes*. GitHub then asks every user to accept the
new permission. Until a user accepts it, their sync is refused, and the app names the missing permission.
If it is still refused after accepting, remove the account in the app and sign in again, so that the new
token carries the permission. Done on the owner's app on 2027-01-02.

## Giving an existing GitHub App Contents: Read and write (P4.55)

[Adding files to the repository](repo-upload.md) writes a branch and a commit with the signed-in
account. On the app's page, `https://github.com/settings/apps/docs-rtl-reader/permissions`, open
**Repository permissions**, set **Contents** to **Read and write**, and choose *Save changes*. GitHub then
asks the owner of every installation to accept the new permission (Settings -> Applications -> the app ->
*Review request*). Until it is accepted, sending is refused and the app says how to grant it; reading,
comments and notes work as before. If it is still refused after accepting, remove the account in the app
and sign in again. A user writes only where GitHub already lets them write: the app never widens that.
Done on the owner's app on 2027-01-02.

## A pull request from a fork, and a gist (P4.56)

The app asks for **no new permission** for these ([repo-upload.md](repo-upload.md)):

- **The fork.** Forking through GitHub's API needs *Administration: write*, which the app does not ask for:
  it would let the app change or delete repositories. When the account has no fork, the app opens GitHub's
  fork page; fork there once. The app then writes the branch in the fork with **Contents: Read and write**,
  so the GitHub App must be installed on the fork too: on *All repositories*, a new fork is included by
  itself; on *Only select repositories*, add the fork (GitHub -> Settings -> Applications -> the app ->
  Configure).
- **The pull request.** A GitHub App opens pull requests only in repositories it is installed on, so in
  someone else's repository GitHub usually refuses it. The app then shows GitHub's comparison page, where the
  pull request opens on the site with one click.
- **The gist.** Sending local files to a gist uses **Gists: Read and write**, as notes do
  ([above](#adding-the-gists-permission-to-an-existing-github-app-p452)).

## What a user does

1. *Add repository* (or Settings -> GitHub account) -> **Sign in with GitHub**. The app
   shows a code of eight letters.
2. *Copy the code and open GitHub*: the browser opens `github.com/login/device`. Paste
   the code, check that the page names this GitHub App, approve.
3. Back in the app the account appears by itself within a few seconds, and *Add
   repository* lists the repositories the app was given.
4. The first time that list is empty: the GitHub App must also be **installed** on the
   repositories to read. *Choose repositories on GitHub* opens
   `https://github.com/apps/<slug>/installations/new`: choose the account, then *Only
   select repositories*. Back in the app the list shows them; a tap clones one.

To take a repository away, or add one: GitHub -> Settings -> Applications ->
*Installed GitHub Apps* -> Configure. To withdraw the sign-in itself: the same page,
*Authorized GitHub Apps* -> Revoke.

## What the app can and cannot do with it

- Read the contents of the installed repositories, read and write pull request
  comments and issues there. With the Gists permission, also create, update and delete the
  user's gists ([notes through GitHub](notes-sync.md), and [local files sent to a gist](repo-upload.md)).
  With Contents: Read and write, add files by a branch and a commit there, or in the user's fork when it is
  installed on it (P4.55, P4.56). Nothing else, and no other repository.
- The token lasts 8 hours and is renewed by the app; a sign-in not used for six months
  ends. *Sign out* deletes it from the device.
- An organisation's owner may have to approve the installation.
