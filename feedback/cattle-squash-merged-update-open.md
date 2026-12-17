# `update` takes a squash-merged update for an open one

- Area: tooling
- Mob: cattle, update 2
- Agent: Claude Code, Claude Opus 5.5
- Cost: a few minutes and a workaround

## What happened

`status cattle` said "an update is open on update/cattle-1" and `update cattle` would have refused to
start. That update was merged as #292, but as a squash, and its branch was never deleted, so
`unmerged()` in `tools/brutalvanilla/workflow.py` (commits the base does not have) counts it as open.
I compared `mobs/cattle` at the branch's tip and at the squash commit (no difference), then called
`workflow.update()` with that one branch counted as merged. The old branch is still there.

## What would help

Delete an update's branch when it is merged, or let `unmerged()` also ask whether the branch's pull
request is merged (`gh pr list --state merged --head <branch>`).
