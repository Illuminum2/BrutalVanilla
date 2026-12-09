# `joints` still cannot check a form's model

- Area: tooling
- Mob: crocodile, animated (moving the animations to the layers)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The brief for this pass asked to run `measure` and `joints` on each form's
model with `--model crocodile_<form>.bbmodel`. `joints` has no `--model`
(`python tools/assets.py: error: unrecognized arguments: --model
zz_before.bbmodel`), as `feedback/alpine_ibex-joints-no-variants.md` already says.
To compare the new clips with the old ones I had to copy the old
`.bbmodel` over the main one, run `joints`, and copy the new one back.

## What would help

A `--model` option for `joints`, as `measure` and `preview` have; it would
serve both a form and a before/after comparison.

Seen again for woolly_rhinoceros (variants step): the calf has a body of
its own and its graze and sleep move it differently, but only its poses
(`measure --pose`) and gaits (`measure --animation`) could be checked,
not its joints.
