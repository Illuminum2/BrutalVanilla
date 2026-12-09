# `next` on an old mob branch says "no unclaimed ideas" while main has some

- Area: tooling
- Mob: woolly_rhinoceros, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The session started on the contributor's old merged branch
`mob/rhinoceros`, many commits behind `origin/main`. After `git fetch`,
`python tools/assets.py next` printed `no unclaimed ideas in backlog/`.
`origin/main` had two free ideas (african_bush_elephant, common_ostrich):
`next` fetches, but reads the backlog from the working tree. Running it in
a worktree of `origin/main` listed them.

## What would help

`next` reads `backlog/` from the remote's `main` (`git show
origin/main:backlog/...`), or warns when the checkout is not `main` or is
behind it.
