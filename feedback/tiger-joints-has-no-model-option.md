# joints cannot check a form, and measure --pose shows a form the adult's pose

- Area: tooling (`joints`, `measure --pose`), variants step
- Mob: tiger, forms old and young
- Agent: Claude Code, Claude Opus 5.5
- Cost: moderate (a helper script to run `joints` on a form; one run of 30 empty results first)

## What happened

The skill says to check the forms like the main model. `measure` and `preview --camera` take
`--model tiger_young.bbmodel`, but `joints` has no `--model`: it always loads `<id>.bbmodel`. My
first loop over the forms passed `--model` to `joints`, and the argument error went into a `grep
CHECK` that printed nothing, so it looked like a clean result until I ran one by hand. I then
called `joints.report()` on `review.load_look(folder, "tiger_young.bbmodel")` from a scratch
script. It found real faults the adult does not have: the cub's big head sat in the path of its
forepaws (1.3 to 2 texels deep in run, swim, pounce and attack).

`measure <id> --model tiger_young.bbmodel --pose sit` poses the cub with `POSES` from build.py as
written for the adult. A form whose poses are scaled in `build()` (the cub's moves in texels at
5/7) gets numbers for a pose its animations never play.

## What would help

- `joints <id> --model <file>` (and `--model <file>:<coat>` for a coat's parts), like `measure`.
- `check <id>` running `joints` over every form's animations and listing the CHECK lines per
  form, since forms are where nobody has looked at the joints yet.
- A note in building.md#forms that `measure --pose` shows the pose as `POSES` has it, not as a
  form's build scales it; or a `pose(form)` hook in build.py that measure calls.
