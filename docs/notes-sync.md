[↑ docs](README.md) · [Root](../README.md)

# Notes through GitHub

> Since [P4.52](roadmap/phase-4-polish.md#p452): quick notes sync between your own devices, and the notes
> on one repository can be shown to other people by a link. Both go through **secret gists** in your GitHub
> account. Nothing is committed to a repository, and the app has no server of its own. Why it was built this
> way: [ADR-0015](adr/0015-notes-through-github.md).

## Allowing gists

The app writes gists with the GitHub account that you choose in Settings -> *Notes*. That account must be
allowed to write gists. Without this permission, GitHub refuses the request, and the app says which
permission is missing.

| How the account was added | What to do |
| --- | --- |
| *Sign in with GitHub* (the GitHub App) | The app's owner opens `https://github.com/settings/apps/docs-rtl-reader/permissions` and sets **Account permissions -> Gists: Read and write**, then saves. GitHub then asks each user to accept the new permission. If the app still says the permission is missing, remove the account in the app and sign in again. See [github-app.md](github-app.md#adding-the-gists-permission-to-an-existing-github-app-p452) |
| Fine-grained token | Edit the token (or create a new one): **Account permissions -> Gists: Read and write**. *Create a token* in the app now opens GitHub's form with this permission filled in. See [github-token.md](github-token.md) |
| Classic token | Tick the **`gist`** scope beside `repo` |

The same permission lets the app send a repository's local files to a gist of its account (P4.56,
[repo-upload.md](repo-upload.md#a-gist-p456)). That gist is a separate one, holding the files as they are, not
encrypted like the notes.

Reading someone else's link needs no permission and no account: a secret gist can be read by anyone who has
its address. What protects the notes is the key in the link (see [Privacy](#privacy)).

## Sync between your devices

1. Settings -> *Notes*. On Android, a file's ⋮ -> *Notes on GitHub…* opens the same tab; on Windows, the notes
   menu above the file -> *Notes on GitHub…*. Choose the account
   if there is more than one.
2. Enter a **sync passphrase** of at least 10 characters, and *Turn on sync*. The first device creates a
   secret gist named *RepoLens RTL: encrypted notes (do not edit)*.
3. On each other device, choose the same account and enter **the same passphrase**. That device then joins
   the same gist.

From then on, the app syncs 3 seconds after it starts and half a minute after any change to a note.
*Sync now* starts a sync at once. *Sync by itself* can be turned off.

- **What travels:** the notes on every repository that has a remote address (host/owner/name). A repository
  is matched by that address, so a repository added separately on two devices still has the same notes on
  both. Notes on files opened from outside the app, or on a repository without a remote, stay on the device.
- **Two devices edit the same note:** the newer edit wins. The other text is kept in that note's history
  ([P4.49](roadmap/phase-4-polish.md#p449)), with its date.
- **A deleted note** is deleted on the other devices at their next sync. The app remembers a deletion for a
  year.
- **A repository that is not on this device:** its notes stay in the gist, unchanged, for the devices that
  have it.
- **Stop on this device** forgets the key on this device. The gist and its notes stay for your other
  devices. To remove everything, delete the gist on gist.github.com.
- **The passphrase cannot be recovered.** A device that enters a wrong one is refused. Nothing is
  overwritten.

## Showing a repository's notes to others

Settings -> *Notes* -> *Share a repository's notes*. Next to a repository, choose *Share…*. This creates a
second secret gist that holds that repository's notes only, encrypted with a new random key. The app then
copies a link of this form:

```
https://gist.github.com/<id>#notes-key=<43 characters>
```

Send the link to whoever should read the notes. While sharing is on, the shared notes follow your own
changes at each sync. *Copy link* copies the same link again. *Stop sharing* deletes the gist, and the
link stops working for everyone who has it. Your shares, like your links, are kept in the sync gist, so the
other devices know about them. Only the account that created a share updates it.

## Reading someone else's notes

Settings -> *Notes* -> *Others' notes* -> paste the link -> *Add*. The notes then appear in the files of
the same repository, if it is added on this device. They are marked with the writer's name, and they are
**read-only**: they cannot be edited or deleted here. They are read again at each sync, or by *Refresh*. A switch beside each link hides its notes or shows them
again, and *Remove* removes the link. A link to a gist on GitHub Enterprise is read through an account on that
server, if there is one.

## Privacy

- Every note file is encrypted on the device with **AES-256-GCM**, after gzip. Each file's name is bound into
  its encryption, so one file cannot be passed off as another. GitHub, and anyone who finds the gist, sees
  only ciphertext.
- In the sync gist:
  - The key is derived from the passphrase with PBKDF2-HMAC-SHA256 and 310,000 iterations. The gist holds
    only the salt and a check value.
  - Repositories appear by a hash of their address, not by name.
  - The device stores the derived key encrypted: Android Keystore on Android, DPAPI on Windows. It is
    excluded from Android backups. The passphrase itself is never stored.
- In a shared gist:
  - The key travels only in the part of the link after `#`, which browsers do not send to the server.
  - Anyone with the full link can read the notes. Anyone without it sees only ciphertext.
- A secret gist is not listed on your profile, but it is not private: anyone with its address can open it.
  This is why the contents are encrypted.

## Files

| Where | File | Content |
| --- | --- | --- |
| Sync gist | `repolens-notes.json` | Format, salt, iterations and a check value. Not secret |
| | `README.md` | What the gist is, in English and Arabic |
| | `notes-<hash>.enc` | The notes of one repository, with its deletions |
| | `links.enc` | Your shares and the links you added |
| Shared gist | `notes.enc` | The repository's notes, the writer's name, and the deletions |
| | `README.md` | What the gist is, and that only the full link opens it |
| Device | `notes-sync.json` | The account, the gist, the last sync, deletions, shares and links |
| | `shared-notes.json` | What was last read from each link |
| | `notes-sync.bin` | The derived key, encrypted (Keystore or DPAPI) |
