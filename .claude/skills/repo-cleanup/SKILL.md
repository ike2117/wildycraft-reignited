---
name: repo-cleanup
description: Use when asked to clean up the repo - delete stale/merged git branches, remove old or orphaned worktrees, and delete temp/untracked junk files (build output, logs, scratch files). Always reports a dry-run plan and gets confirmation before deleting anything.
---

# Repo cleanup

Clean up stale git branches, old/orphaned worktrees, and temp/unnecessary files. **Always survey all three first, present one unified dry-run plan, and get explicit user confirmation before deleting anything.** Deletions of branches, worktrees, or ignored local files can lose unpushed work.

## Ground rules

- **Never delete**: the primary branches (`main` and `legacy`), the current branch (or current detached `HEAD`), the current worktree, the main checkout (first entry in `git worktree list`), or any `locked` worktree unless explicitly unlocked and confirmed.
- **Stay in the current worktree**: run commands from the current worktree root (`git rev-parse --show-toplevel`); do not `cd` to the main checkout.
- **No blanket destructive commands**: never run `git clean -fdx`, `git reset --hard`, bare `git stash` (stashes are shared across worktrees), or `git gc --prune=now` (unsafe with active worktrees and drops the recovery grace period).
- **Protect local state**: never delete `.env`, `.env.*`, `reference/`, `run/`, `runs/`, or `.claude/settings.local.json` without explicit confirmation — including gitignored copies inside a worktree being removed.
- **Safe deletes first**: prefer `git worktree remove` (without `--force`) and `git branch -d`. Escalate to `--force`, `unlock`, or `-D` only for items the user confirmed individually after seeing what will be lost.

## 1. Survey (no deletions)

### Branches and worktrees

```bash
git fetch --prune origin                 # refreshes remote refs; if offline/fails, note stale state and don't trust [gone], origin/main, or origin/legacy
git worktree list --porcelain            # path, HEAD, branch vs detached, locked [reason], prunable
git worktree prune --dry-run -v          # orphaned worktree metadata
git branch -vv                           # '*' current, '+' checked out in another worktree, [gone] upstream
git branch --merged origin/main          # ancestors of origin/main (includes 0-commit branches)
git branch --merged origin/legacy        # ancestors of origin/legacy (includes 0-commit branches)
gh pr list --state all --json number,headRefName,headRefOid,state,mergedAt --limit 100   # if gh is installed & authed
```

For each local branch (excluding `main` and `legacy`) gather:
- **Merged**: `git merge-base --is-ancestor <branch> origin/main` or `git merge-base --is-ancestor <branch> origin/legacy` (note: also true for newly created 0-commit branches).
- **Squash-merged**: `gh` PR `state == MERGED` **only if** `git rev-parse <branch>` matches `headRefOid` (guards against reused names or post-merge commits). Without `gh`, use a squash tree check against the branch's target (`origin/main` or `origin/legacy`):
  ```bash
  base=$(git merge-base origin/main <branch>)
  git cherry origin/main "$(git commit-tree <branch>^{tree} -p "$base" -m _)"   # '-' prefix = net diff already in target
  ```
- **Unpushed / unique commits**: `git log origin/main..<branch> --oneline` (or `origin/legacy..<branch>` for legacy feature branches), and if `git rev-parse --verify --quiet <branch>@{u}` succeeds, `git log <branch>@{u}..<branch> --oneline` (use `<branch>@{u}`, not bare `@{u}`). A branch with no upstream and commits ahead of its target has local-only work.
- **Last activity**: `git log -1 --format=%cr <branch>`.

For each non-`prunable` worktree path gather:
- **Dirty / in-progress state**: `git -C <path> status --short` (and `git -C <path> status` when detached or conflicted to catch paused merge/rebase/cherry-pick).
- **Protected gitignored files**: `git -C <path> status --ignored --short` (check for `.env*`, `reference/`, `run/`, `runs/`, `.claude/settings.local.json`).
- **Locked**: noted by `locked` in `git worktree list --porcelain` (record reason).
- **Detached HEAD**: noted by `detached` in porcelain output. Check reachability (`git branch -a --contains <sha>` and `git tag --contains <sha>`). If unreachable from any branch/tag, removing the worktree orphans commits — list `git log origin/main..<sha> --oneline`.

### Temp and unnecessary files (current worktree)

```bash
git status --short                       # untracked files
git clean -nd                            # untracked files/dirs (dry run)
git clean -ndX                           # ignored files/dirs (dry run)
git ls-files | grep -E '\.(log|tmp|orig|rej|swp)$|\.DS_Store$' || true
git ls-files -z | xargs -0 du -k 2>/dev/null | sort -rn | head -n 10
```

Typical WildyCraft junk candidates (verify untracked/ignored first): `build/`, `out/`, `logs/`, `crash-reports/`, `*.log`, `*.tmp`, `*.swp`, `*.orig`/`*.rej`, `.DS_Store`, scratch files in the repo root.

## 2. Classify

- **Safe to delete** (still needs confirmation):
  - **Branches**: merged into `origin/main` or `origin/legacy` (not `main`/`legacy` itself, and not a recent 0-commit WIP branch) or verified squash-merged (`headRefOid` matches or squash check `-`), with no unpushed commits, and not checked out in a kept worktree.
  - **Worktrees**: clean, unlocked, no protected gitignored files, not current/main, and either its branch is safe to delete or (if detached) its `HEAD` is reachable from `origin/main`, `origin/legacy`, or another branch/tag.
  - **Orphaned worktree metadata**: unlocked entries from `git worktree prune --dry-run -v`.
  - **Files**: confirmed untracked/ignored temp/build junk outside protected paths.
- **Needs review** (requires individual confirmation; show commits, diff stat, lock reason, or file list):
  - Unmerged branches, **closed (unmerged)** PRs, `[gone]` upstreams with unique commits, local-only/unpushed commits, or branches with commits beyond a merged PR's `headRefOid`.
  - Dirty worktrees, worktrees with in-progress merge/rebase or protected gitignored files, locked worktrees, or detached-HEAD worktrees with unreachable commits.
  - Recent activity (< 7 days) or 0-commit branches in existing worktrees (may belong to an active session).
  - Tracked junk or unexpectedly large tracked files.
- **Keep**: `main`, `legacy`, current branch/detached `HEAD`, current worktree, main checkout, branches with open PRs, branches checked out in worktrees being kept, and protected local state files.

## 3. Present the plan and confirm

Show one unified table covering all items: `Item | Type (worktree/branch/file) | Category | Evidence | Proposed action`. Include commit lists, dirty files, lock reasons, or sizes for every **Needs review** item. Ask for explicit confirmation before deleting anything (use `AskUserQuestion` when items need individual choices).

## 4. Execute (after confirmation)

Order matters: **worktrees first, then branches, then files** (a branch checked out in a worktree cannot be deleted until its worktree is removed).

```bash
# 1. Worktrees
git worktree unlock <path>               # only if locked AND explicitly confirmed
git worktree remove <path>               # add --force only if dirty AND explicitly confirmed
git worktree prune                       # only if prune --dry-run reported entries and confirmed

# 2. Branches
git branch -d <branch>                   # checks merge against HEAD/upstream
git branch -D <branch>                   # only if confirmed: squash-merged, abandoned, or merged into target while current HEAD is behind
git push origin --delete <branch>        # remote branches: ONLY if user explicitly asked (never origin/main or origin/legacy)

# 3. Files (explicit paths only — never blanket git clean -fdx)
rm -- <file>                             # confirmed untracked/ignored file (verify untracked first)
rm -r -- <dir>                           # confirmed untracked/ignored dir (e.g. build/)
git rm -- <path>                         # confirmed tracked junk (leave uncommitted unless asked)
```

Only run plain `git gc` (never `git gc --prune=now`) if the user explicitly asks.

## 5. Report

Summarize what was removed, what was kept and why, anything needing manual follow-up (such as remote branches left intact or tracked removals left uncommitted), and any commands that failed.
