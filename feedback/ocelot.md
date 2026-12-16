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
- Update 1: swing 26 -> 36, duty 0.30 -> 0.25 and cycle 0.4 -> 0.214 s gave stride 1.562 blocks and 7.30 blocks/s (factor 3.1 -> 1.0) with the heave left at 0.2: unlike the lynx no foot sank, so no body bob change was needed. The contributor shipped at the first hand-over.

## What did not work

- `joints` and `preview` take no `--model`, so the kitten's joints and pictures could only be
  checked through `check` and `measure --model`; `measure` does take it.
- The texture rules use absolute heights (`p.y`), so a form with a lower body needs every rule
  shifted; there is no helper for heights relative to the body.
- `--pose` reads the module-level `POSES`, so a mob whose poses depend on the form needs a second,
  adult-only `POSES` table kept beside `make_poses()`.
- Update 1: the lynx's update for #253 (PR #312) was the closer recipe than the domestic cat's: at the cats' duty 0.22 `gait.read_stride` read 0.876 blocks instead of the keyed 1.686 on these 5-texel column legs, so `behaviour_check.py speeds` showed 3.84 instead of 7.3 and `measure --animation run` printed false slides of 2.8 texels. Duty 0.25 reads cleanly (keyed and read agree to 0.003); the problem is filed by the lynx update (`feedback/eurasian_lynx-short-duty-stride.md`).

## Tips and tricks

- For forms with other leg lengths, build the poses in a function of the hips, the body's middle
  and `k` = legs below the body / adult's; call it from `build(form)` with the built parts' pivots.
- In texture rules, read heights through one `height(p)` that adds a per-form lift, so the adult's
  thresholds stay as they are.
- A sleep loop's breathing `between(...)` must run past the loop's end, or its fade opens the seam.
- With 2-wide legs on a 6-wide body, keep every centred box an even width (the head 6, the muzzle 4):
  `attach` refuses odd differences.
- Update 1: sweep swing and duty in one throwaway script: import build.py with `mobs/<id>` and `tools` on `sys.path`, set `RUN_SWING` and `BOUND` on the module, wrap `gait.walk` to keep its `Result`, `build(form)`, and compare `result.stride` with `gait.read_stride(model, 'run', legs)` and `gait.contacts(...)` per leg; a pair where the two strides disagree is a duty the play file will misread. Then the cycle is stride / plan speed.

## Problems found

- `joints` and `preview` have no `--model` option for forms (see above).
- Update 1: no new CHECK in `joints` for the run; the kitten's old head-into-front-leg CHECK is gone and its hind leg-tail gap (0.84/0.98, a contact) was already there (0.86/0.9). Feet while down slide at most 0.11 texel and sink at most 0.10 (main 0.04/0.05; kitten 0.07/0.08). Playing the run in the game at 7.3 blocks/s (4.7 bounds a second) is left for the owner's lab.
