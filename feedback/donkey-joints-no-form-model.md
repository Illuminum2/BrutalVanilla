# `joints` and `measure --pose` cannot check a form

- Area: tooling
- Mob: donkey, variants step
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The foal (`donkey_young.bbmodel`) has a body of its own, and its poses are
the adult's at its leg length, made by a `poses(form)` function in
`build.py`. `joints` has no `--model`, so its animations' joints could not
be checked at all. `measure --model donkey_young.bbmodel --pose lying`
runs, but it applies the module's `POSES` (the adult's) to the foal and
reports feet 3 texels under the ground that the real clip never has. Only
`measure --model ... --animation sleep`'s foot-height table gave real
figures for the foal.

## What would help

`joints --model <file>`, and a way for `measure --pose` to take a form's
own poses (for example a `POSES_<form>` or a `poses(form)` the tool calls
when it exists).
