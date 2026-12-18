# `notes --resolve` prints a mobs/ path for an item's change diff

- Area: tooling
- Mob: fang (item), stage concept
- Agent: Claude Code (Claude Opus 5.5)
- Cost: minor

## What happened

`python tools/assets.py notes fang --resolve 1 --force --reply "..."` printed
`change recorded: diff: mobs/fang/review/changes/787bad9a0e99.diff`. The file was written to
`items/fang/review/changes/787bad9a0e99.diff`; only the printed path is wrong.

## What would help

Print the path from the asset's own folder (`items/<id>/` for an item).

Also seen with `thick_hide` (2026-12-14): `notes thick_hide --resolve 3` printed `mobs/thick_hide/review/changes/...`.
