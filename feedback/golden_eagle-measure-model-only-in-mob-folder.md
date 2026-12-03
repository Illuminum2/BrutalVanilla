# measure --model cannot measure a model in options/ or elsewhere

- Area: tooling
- Mob: golden_eagle, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

To compare two candidate perch angles before offering them, I built them with
`build golden_eagle --out mobs/golden_eagle/options/p45.bbmodel` and ran
`measure golden_eagle --model mobs/golden_eagle/options/p45.bbmodel`. It said
`'mobs/golden_eagle/options/p45.bbmodel' is not a model file name`; with
`--model options/p45.bbmodel` the same, and `--model p45.bbmodel` looked for
`mobs/golden_eagle/p45.bbmodel`. It only measures `<id>_<name>.bbmodel` in the
mob's folder, so I copied each option there under a variant-like name,
measured it and deleted the copy.

## What would help

Let `measure` (and `joints`) take any path to a `.bbmodel`, at least inside the
mob's `options/` folder, since the two-options step builds models there.
