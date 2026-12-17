# Push to GitHub account **kalai296**

This machine’s SSH key is tied to **kalaimani-r** (`ssh -T git@github.com`), not **kalai296**. Create the repo under kalai296, then authenticate as kalai296 for the push.

## 1. Create the repository (browser)

While logged in as **kalai296**, create an **empty** repo (no README/license):

Repo on your account: **[kalai296/test-case-tracker-](https://github.com/kalai296/test-case-tracker-)** (note the trailing `-` in the name).

## 2. Authenticate as kalai296

**HTTPS + PAT (simplest)**

1. kalai296 → Settings → Developer settings → [Personal access tokens](https://github.com/settings/tokens)
2. Create a token with **repo** scope.
3. Push (use kalai296 as username, token as password):

```bash
cd /Users/kalaimani.r/test-case-tracker
git remote add kalai296 https://github.com/kalai296/test-case-tracker-.git   # skip if exists
./scripts/push-to-kalai296.sh
```

**SSH (second GitHub account on one machine)**

```bash
ssh-keygen -t ed25519 -C "kalai296-github" -f ~/.ssh/id_ed25519_kalai296
cat ~/.ssh/id_ed25519_kalai296.pub   # add at https://github.com/settings/keys (kalai296)
```

`~/.ssh/config`:

```
Host github-kalai296
  HostName github.com
  User git
  IdentityFile ~/.ssh/id_ed25519_kalai296
```

```bash
git remote set-url kalai296 git@github-kalai296:kalai296/test-case-tracker-.git
./scripts/push-to-kalai296.sh
```

## 3. Branches pushed

- `switch-to-mysql` (current feature branch)
- `main`

Uncommitted local changes (e.g. `playwright/`) are not included until you commit and push again.