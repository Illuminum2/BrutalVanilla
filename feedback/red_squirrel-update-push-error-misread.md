# `update` takes a failed push for "someone else started this update"

- Area: tooling
- Mob: red_squirrel, stage animated (update for #53)
- Agent: Claude Code, Claude Opus 5.5
- Cost: a few minutes

## What happened

`update red_squirrel --issue 53` said "the push of update/red_squirrel-1
was refused, so someone else started this update first (or the remote
cannot be written)". The remote had answered `[remote rejected] (failed)`,
no such branch existed on it, and the same command worked a minute later.

## What would help

After a refused push, look whether the branch exists on the remote
(`git ls-remote`): if not, say that the push failed and to run the
command again.
