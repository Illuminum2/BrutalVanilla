# `joints --sweep` prints no part at all

- Area: tooling
- Mob: domestic_cat, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`python tools/assets.py joints domestic_cat --sweep` printed the rest
report and the sweep's heading, then nothing: no part, no axis. The same
for `eurasian_lynx` (its many lines are the animation reports; the sweep
part is empty there too).

The cause, as far as I can tell: `cmd_joints` loads the model through
`review.load_look`, and `bbmodel.look` rebuilds the groups with
`dataclasses.replace` while the cubes keep pointing at the old groups.
`sweep_report` then finds no cube inside any group (`id(b.part) in
inside` is never true) and skips every group. Calling
`joints.sweep_report(joints.Rest(bbmodel.load(path)), 20)` directly on
the plain model gives the full table (51 lines for the cat).

## What would help

Have `look` re-point the cubes at the new groups (or have the sweep
match groups by name), and a test that `joints --sweep` lists the parts
of a small model.
