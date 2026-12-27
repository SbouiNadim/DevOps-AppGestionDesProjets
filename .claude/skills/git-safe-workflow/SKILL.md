---
name: git-safe-workflow
description: Safe Git procedures that protect uncommitted user work. Use before any Git operation beyond read-only inspection (staging, committing, pushing, pulling, merging, rebasing, switching branches, stashing, resetting, changing remotes), when the user asks about branches, remotes, diffs or conflicts, or when something in Git "looks wrong" (lost files, detached HEAD, diverged branch).
---

# Git Safe Workflow

Protect the user's work first; move the repository forward second. **Commits, pushes, branch switches, history rewrites and remote changes always need explicit approval from the user in chat.**

## Core concepts (learn these)

- **Working tree**: files on disk. **Index/staging area**: what the next commit will contain. **HEAD**: the commit you are on.
- **Branch**: a movable pointer to a commit. **Remote-tracking branch** (`origin/main`): your last *downloaded* copy of the remote's branch, not live.
- **fetch** downloads without changing your files. **pull** = fetch + merge (or rebase) into your branch, which *does* change files.
- **merge** keeps history and adds a merge commit; **rebase** rewrites your commits on top of another base (new hashes, so never on shared, already-pushed branches without team agreement).
- Untracked files are **not** protected by Git: `git clean` or overwriting them is unrecoverable.

## Workflow

### 1. Orient (always, read-only)
```bash
git rev-parse --show-toplevel        # confirm the repo root
git status                           # changes, branch, ahead/behind
git branch -vv                       # local branches + upstream
git remote -v                        # where push/pull go
git log --oneline --graph -15 --all  # recent history shape
git stash list                       # forgotten stashes
```
Report: branch, upstream, ahead/behind, modified/untracked files. **Flag any uncommitted work that is not yours.**

### 2. Inspect before changing
```bash
git diff                 # unstaged changes
git diff --staged        # what would be committed
git diff --stat main...HEAD   # what this branch adds versus main
```
Read the diff and summarise it in plain language before suggesting a commit.

### 3. Propose, then wait
Present the exact commands you plan to run and their effect, for example:
> I'd like to stage `src/Foo.java` and `src/Bar.java` (not `.idea/`) and commit with message "fix(localisation): validate city name". Approve?

### 4. Execute only the approved commands
- Stage specific paths (`git add path/...`), never blind `git add -A` in repos with generated files (Unity `Library/`, `target/`, `node_modules/`, `.idea/`).
- After committing: `git log -1 --stat` to show what was recorded.
- Push only on approval: `git push origin <branch>` (never `--force`; if needed, propose `--force-with-lease` and explain why).

### 5. Verify
See **Verification** below.

## Verification

After any approved Git operation, show evidence:
- `git status`: the working tree is in the expected state, and no user files disappeared or changed unexpectedly.
- `git log --oneline -3` / `git log -1 --stat`: the commit contains exactly the intended files.
- `git branch -vv`: the branch and upstream are as expected; ahead/behind counts make sense.
- After a push: `git status` says "up to date with origin/<branch>".
- After resolving a conflict: the project builds or opens, and no conflict markers remain (`git diff --check`, or `grep -rn '<<<<<<<'`).

## Operations that always require explicit approval

| Operation | Risk |
|---|---|
| `git commit`, `git push` | Publishes or records work |
| `git checkout <branch>` / `git switch` with local changes | Can carry or block changes |
| `git pull` | Changes files, can create conflicts |
| `git merge`, `git rebase`, `git cherry-pick` | Changes history and files |
| `git stash` / `git stash pop` | Stash conflicts, forgotten stashes |
| `git remote add/set-url/remove` | Changes where code goes |
| `git reset --hard`, `git clean -fd`, `git checkout -- .`, `git restore .` | **Destroys uncommitted work** |
| `git push --force`, `git branch -D`, `git rebase` on pushed branches | **Rewrites shared history** |

For the destructive rows: first create a safety net (`git branch backup/<date>` or `git stash push -u -m "safety"`), state exactly what will be lost, and get a clear "yes".

## Conflict resolution

1. `git status` lists conflicted files. Open each and read both sides (`<<<<<<<` ours / `>>>>>>>` theirs).
2. Explain to the user what each side intended. Never pick a side blindly.
3. Binary/serialized files (Unity `.unity`, `.prefab`, `.asset`, images) **cannot be merged by hand reliably**: choose one version deliberately with the user (`git checkout --ours/--theirs <file>`), then re-apply the other side's change in the editor.
4. After resolving: build/run tests, then `git add` the files and wait for approval to commit.

## Troubleshooting

| Symptom | Diagnosis | Safe fix |
|---|---|---|
| "I lost my commit" | `git reflog` shows every HEAD position | `git branch rescue <hash>` |
| Detached HEAD | You checked out a commit/tag | `git switch -c <new-branch>` to keep work |
| "Your branch and origin/x have diverged" | Both sides have new commits | Fetch, inspect `git log --oneline HEAD...origin/x`, then propose merge or rebase |
| Push rejected (non-fast-forward) | Remote has commits you don't | `git fetch` then integrate. **Not** `--force` |
| Huge diff of files you didn't touch | Line endings (CRLF/LF) or generated files | Check `git diff --stat`, `.gitattributes`, `core.autocrlf`; don't commit until understood |
| Credentials prompt / auth failure | Token expired or missing | User fixes it in their credential manager. Never paste tokens into chat or files |

## Common mistakes

- Committing generated folders or secrets (`.env`, `application-local.properties` with passwords). Check `git diff --staged` for them every time.
- Working on `main` of a shared team repo: propose a feature branch first.
- Running `git pull` with uncommitted changes, which leads to messy conflicts. Commit or stash first, with approval.
- Assuming `origin/main` is current without `git fetch`.

## Example prompts

- "What's the state of my repo and is it safe to switch branches?"
- "Review my diff and propose a commit message. Don't commit yet."
- "I have a merge conflict in a scene file, help me resolve it safely."
- "Explain the difference between my branch and origin/main."
