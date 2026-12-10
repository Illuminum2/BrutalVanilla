# `joints` cannot check a form's model

- Area: tooling
- Mob: polar_bear, variants step
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The cub (`polar_bear_young`) has its own body and its poses are fitted
to it (positions scaled by its leg length, the body turning about its
own hind hips). `measure --model polar_bear_young.bbmodel --animation
walk` checked its feet, but `joints` has no `--model`, so its rear,
attack, eat_ground and sleep could only be looked at in pictures.
(`alpine_ibex-joints-no-variants.md` reported the same for the old
`[variants]`.)

## What would help

`joints <id> --model <file>` (or `--form <name>`), as `measure` and
`preview --camera` have.
