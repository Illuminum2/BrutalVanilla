# `joints --sweep` prints only its header for the sheep

- Area: tooling
- Mob: domestic_sheep, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

`python tools/assets.py joints domestic_sheep --sweep` (also `--sweep 20`, `--sweep 25`)
printed the rest report and the line "range of motion: each part turned alone ..." and
nothing after it, in about one second, exit code 0. Calling the library directly on the same
file, `joints.sweep_report(joints.Rest(bbmodel.load(path)), 20)`, returns 81 lines with a row per
group and axis. So the difference is in what the CLI loads: `cli._load` goes through
`review.load_look`, and the sweep finds no group to turn in that model. The sheep has a group
`wool_<part>` inside each part it covers (a layer the game hides on a shorn sheep); that may be
what `load_look` treats differently. I did not dig further.

## What would help

Make `--sweep` use the same groups as the rest report, or print a line when it skips every
group ("no part to sweep: ..."), so an empty sweep is never read as "no problems".
