# `joints` cannot check a variant

- Area: tooling
- Mob: alpine_ibex, variants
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

- capercaillie (2026-12-06): the brief asked for `joints` on the form `capercaillie_female.bbmodel`.
  `joints capercaillie --model ...` fails with "unrecognized arguments"; in a loop that hid the
  error, it looked like a clean run at first. A throwaway script calling `joints.report()` on the
  loaded form found 5 CHECK lines (a gap of 0.53 texel at the head in the walk, 0.57 at the legs in
  flight), fixed in the form's boxes.
- chicken (2026-12-10): the same; the rooster's and the chick's joints could not be checked, only their walks with `measure --model`.
- spotted_hyena (2026-12-10): the same for the form `spotted_hyena_young.bbmodel`. A throwaway
  script calling `joints.report()` on `review.load_look(...)` of the form found the cub's head
  1.06 texels inside its folded forelegs in `sleep`, which `joints spotted_hyena` (the adult) did
  not show; fixed in the poses.
