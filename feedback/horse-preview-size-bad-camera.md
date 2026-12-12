# `preview --size 400` fails as "bad camera"

- Area: tooling
- Mob: horse, variants
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`preview horse --model horse.bbmodel:white --camera 35,15 --size 400` printed
`bad camera: not enough values to unpack (expected 2, got 1)`. The camera was right: `--size`
wants `WxH`. In a loop with the output thrown away, the failure left the old
`camera_35_15_1.png` in place, so every coat seemed to render as the same chestnut horse.

## What would help

Have the error name `--size` and its `WxH` form, or accept a single number as a square.
