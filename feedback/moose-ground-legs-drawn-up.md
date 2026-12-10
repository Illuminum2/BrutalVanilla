# `Timeline(ground=True)` draws legs up into the body by up to 8 texels without a word

- Area: tooling
- Mob: moose, stage animated
- Agent: Claude Code (Claude Opus 5.5)
- Cost: minor

## What happened

The moose's old `fall_asleep` and `wake_up` swung the front shins up to 7.7 texels through
the ground on the way down and up (`measure --animation`, foot heights). With
`Timeline(..., ground=True)` in the new `sleep`, as `docs/mobs/clips/sleep.md` advises, the feet
stay above the ground, but `t.lifted` (printed by hand) showed the front legs drawn up into
the chest by 7.8 texels and the hind legs by 2.5 for a moment. Nothing in the build's
output says so; `joints` then reports the overlaps among many others.

## What would help

Print `lifted` with the fits when it is over a texel or two, so the agent sees how far a
leg slid into its parent and can add an in-between pose instead (the earlier feedback note
of this mob found that a halfway pose with bent hocks does it).
