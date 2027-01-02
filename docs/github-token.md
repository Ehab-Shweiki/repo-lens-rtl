[↑ docs](README.md) · [Root](../README.md)

# The GitHub token

> How to create the personal access token the app accepts, and what each permission
> is for. Since P3.5 this is the **second** way to sign in, behind *Use an access token
> instead*; the first is [Sign in with GitHub](github-app.md). Why a token and how it is
> stored: [ADR-0004](adr/0004-github-token-auth.md). Since P4.43 a token makes one GitHub
> account among others, and the other sites take a token too ([below](#other-sites),
> [ADR-0013](adr/0013-accounts-on-several-sites.md)).

## Fine-grained token (recommended)

On github.com: Settings -> Developer settings -> Personal access tokens ->
Fine-grained tokens -> Generate new token
(`https://github.com/settings/personal-access-tokens/new`).

1. **Repository access**: *Only select repositories*, and choose the repositories you
   read in the app (or *All repositories*).
2. **Repository permissions**:

| Permission | Level | Needed for |
| --- | --- | --- |
| Contents | Read and write | cloning and updating private repositories; reading what a commit changed, commenting on it and reading the comments on it. *Write* is only for [adding files to the repository](repo-upload.md) by a pull request or a commit (P4.55): Read-only is enough for everything else |
| Pull requests | Read and write | finding the branch's pull request, reading its review comments, writing them and replying |
| Issues | Read and write | creating an issue from selected lines |
| Metadata | Read-only | added by GitHub automatically |
| Gists (under **Account permissions**) | Read and write | [notes through GitHub](notes-sync.md): syncing notes between your devices and sharing a repository's notes (P4.52); [sending local files to a gist](repo-upload.md) (P4.56) |

**A pull request from a fork (P4.56).** A fine-grained token cannot fork for the app (that needs
*Administration: write* on a repository it does not own), and usually cannot open a pull request in someone
else's repository. So: fork once on GitHub's page (the app opens it), give the token the fork (*All
repositories*, or add it) with **Contents: Read and write**, send, and open the pull request from GitHub's
comparison page, which the app shows. A classic token does the whole way in the app.

Reading private repositories needs **Contents** only; add the other two when you want
to comment. When a permission is missing the app does not guess: the comment stays on
the device and says which permission GitHub asked for. A token with *Issues* but
without *Pull requests* can still send every comment with *Send as an issue*.

## Classic token

Settings -> Developer settings -> Personal access tokens -> Tokens (classic), with the
scope **`repo`**, and **`gist`** for [notes through GitHub](notes-sync.md) and for sending local files to a
gist. `repo` covers everything above for every repository you can reach, which is more than the app needs;
it also lets the app fork a repository and open a pull request from the fork (P4.56). For public repositories
only, **`public_repo`** is enough for that.

## In the app

Settings -> *Accounts* -> *Add account* -> *GitHub* -> *Use an access token instead*. *Create a token* opens GitHub's page with the name and the
four permissions above already filled in (on Android, and on Windows since P5.12): choose the repositories and the expiry
(GitHub proposes 30 days), generate, copy. Then paste the token and tap *Sign in*. The app checks it, shows the account
name, and keeps the token encrypted on the device. *Remove* deletes it. A token that
expired or was revoked signs its account out the next time GitHub refuses it; its repositories stay
with it until a new token is entered.

A repository address copied in its SSH form (`git@github.com:owner/name.git`) is
turned into the https form, because the app signs in with the token, not an SSH key.

An organisation may require approval of fine-grained tokens, or SSO authorisation of a
classic token, before its repositories open.

## Other sites

Settings -> *Accounts* -> *Add account*, then the site. *Create a token* opens the site's page; give
the token these scopes only (reading):

| Site | Where the token is created | Scopes |
| --- | --- | --- |
| GitLab (or a server of your own) | User settings -> Access tokens | `read_user`, `read_api`, `read_repository` |
| Bitbucket | Atlassian account -> Security -> API tokens (*Create API token with scopes*, app Bitbucket); the app also asks for the account's email | `read:user:bitbucket`, `read:workspace:bitbucket`, `read:repository:bitbucket` |
| Codeberg, Gitea or Forgejo | Settings -> Applications -> Generate new token | `read:user`, `read:repository` |

A server of your own is written by its `https` address (with its port, if any). Each repository then
uses the one account bound to it, and its token goes to that server only.
