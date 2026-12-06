# check asks to rerun preview for animation strips that preview no longer makes

- Area: tooling (`check`, `preview`)
- Mob: heron, update 2, animations moved to layers
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The heron's `preview/` still held the committed strips `anim_<name>_8.png` of every old clip. After the
rebuild `check heron` gave ten problems: seven strips "out of date. Run: python tools/assets.py preview
heron" and three (`idle`, `fall_asleep`, `wake_up`) "not an image the preview tool makes". Running
`preview heron` writes `turnaround.png` and the single views only, so it neither refreshes the seven nor
clears the message; the moved mobs on `main` (the capercaillie, the golden eagle) have only
`turnaround.png`. Deleting every strip (`git rm mobs/heron/preview/anim_*.png`) and running `preview`
left 0 problems.

## What would help

`check` could say for a strip that `preview` no longer makes them by default and that it should be
removed, instead of naming `preview` as the fix; or `update` could remove the strips of a mob it opens.
