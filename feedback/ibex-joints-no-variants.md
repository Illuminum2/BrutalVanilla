# `joints` cannot check a variant

- Area: tooling
- Mob: ibex, variants
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`measure` takes `--model ibex_winter.bbmodel`; the help text of `joints`
lists no such option. The winter variant adds fur planes (`ruff`). One
went 0.76 texel into the front legs in the `strike` pose. Only
`measure --model ... --pose strike` showed it, so the moments between
the poses were not checked.

## What would help

A `--model` option for `joints`, as `measure` and `preview` have.
