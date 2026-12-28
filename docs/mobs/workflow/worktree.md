# A worktree for the mob

How every session starts: pull, then work in `.worktrees/<id>/`.

## 0. Pull first, in a worktree of the mob's own

Every session starts by pulling, before anything is read or changed: the
guides, skills and tools on `main` change often.

**Each mob is made in a git worktree of its own**, `.worktrees/<id>/`
inside the repository (git-ignored): its own folder with its own branch,
files and review page, so several agents can work on different mobs on
the same machine at the same time. The checkout you cloned, the *main
checkout*, stays on `main`: there you pull, run `next`, and add or
remove worktrees, nothing else. Never switch its branch, and never
change another mob's worktree. Inside a worktree, run every command
from its root (`cd .worktrees/<id>`) with the main checkout's virtual
environment active, or call it by path (`../../.venv/bin/python`, on
Windows `..\..\.venv\Scripts\python`).

```sh
git status --short                     # in the main checkout: must be empty
git switch main                        # only if it is not on main
git pull
```

- **A new mob, or an update of a merged one:** make its worktree from
  the current `main`, go into it, then claim (step 1) or start the update
  ([updating a merged mob](update.md#updating-a-merged-mob)) there:

  ```sh
  git worktree add --detach .worktrees/<id> origin/main
  cd .worktrees/<id>
  ```

- **Continuing a claimed mob or an open update:** go into its worktree
  (`cd .worktrees/<id>`) if it exists, or make one on the mob's branch
  (`mob/<id>`, or `update/<id>-<n>`; `status <id>` names it) with
  `git worktree add .worktrees/<id> <branch>`. Then `git pull` there, so
  you have what was pushed from another computer or session. Then take in
  the current tools and guides: `git merge origin/main`. If it says
  "Already up to date", go on. If it merged, read what changed in the
  guides and skills you use (`git diff HEAD@{1} --stat -- docs .agents
  AGENTS.md mobs/AGENTS.md`) before you go on, run `build <id>` and `check <id>` once,
  and push. If it stops with a conflict, or `git pull` refuses because of
  uncommitted changes, do not resolve it by guessing and never discard
  work: `git merge --abort`, tell the contributor what conflicts, and
  wait for their word.

Pull again before `ship`, and whenever the contributor says something
changed on GitHub.

Once the mob's pull request is merged or closed, remove its worktree
from the main checkout: `git worktree remove .worktrees/<id>` (its
reference images go with it; they were never committed).
