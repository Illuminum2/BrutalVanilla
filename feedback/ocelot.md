# Feedback: ocelot

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, model 0, texture 0, animated 0, variants 0 (every stage approved without notes)

## What worked well

- Starting from the lynx (`mobs/eurasian_lynx/`): its part list, ramps, poses and timelines fitted a
  smaller cat after scaling the vertical offsets by the leg length; every stage was approved first try.
- `measure --pose <name>` listing the lowest point per part found three poses with parts in the
  ground (the tail in `sit`, the forefeet in `feeding`, a commented-out `legs(...)` in `sit`) before
  the contributor saw them.
- `check` naming the loop seam by part and channel (`'body' scale by 0.0181`) made the sleep loop
  fix a one-line change.
- `build <id> --compare` confirmed the forms refactor left the main model byte-identical.

## What did not work

- `joints` and `preview` take no `--model`, so the kitten's joints and pictures could only be
  checked through `check` and `measure --model`; `measure` does take it.
- The texture rules use absolute heights (`p.y`), so a form with a lower body needs every rule
  shifted; there is no helper for heights relative to the body.
- `--pose` reads the module-level `POSES`, so a mob whose poses depend on the form needs a second,
  adult-only `POSES` table kept beside `make_poses()`.

## Tips and tricks

- For forms with other leg lengths, build the poses in a function of the hips, the body's middle
  and `k` = legs below the body / adult's; call it from `build(form)` with the built parts' pivots.
- In texture rules, read heights through one `height(p)` that adds a per-form lift, so the adult's
  thresholds stay as they are.
- A sleep loop's breathing `between(...)` must run past the loop's end, or its fade opens the seam.
- With 2-wide legs on a 6-wide body, keep every centred box an even width (the head 6, the muzzle 4):
  `attach` refuses odd differences.

## Problems found

- `joints` and `preview` have no `--model` option for forms (see above).
