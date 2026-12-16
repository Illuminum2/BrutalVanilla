# Feedback: european_rabbit

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 0, texture 0, animated 2, variants 3

## What worked well

- Concept questions on the page (`--questions-file`, three at once with
  recommendations) settled the thump, the coats and the young form in
  one round.
- Building in numbers first: the part list and proportion sheet in
  build.py, then `measure`, caught a nose-to-rump length of 10 texels
  where the sheet said 8 (the head only touched the chest) before the
  contributor saw it.
- `joints --animation` found the forelegs swinging into the skull in
  the run and the stretch (1.3 to 1.5 texels), and `measure --pose`
  found a sit-up whose feet sank 1 texel. All were fixed before handover.
- Reusing ramps: five existing ramps covered the main coat and all five
  coats, with no new ramp.
- The marmot's `look()` and its clip note (draw the reared head out of
  the body) applied directly to the contributor's lookout note.
- Update 1: (run timing for #253) the #269 selector check, `measure --animation run` and `gait.walk`'s result per form answered the whole update in numbers; the contributor shipped without notes.

## What did not work

- A form's poses could not be measured, and a leg poking through the
  body's top was found by the contributor, not a tool
  ([european_rabbit-form-poses-and-pokes.md](european_rabbit-form-poses-and-pokes.md)).
- The rework rule wants an Exceptions line that does not exist yet
  ([european_rabbit-rework-exception-missing.md](european_rabbit-rework-exception-missing.md)).
- Two coat names of the idea (`gold`, `salt`) were not in the variant
  vocabulary; the idea form could check names against it.
- Python string-replace edits on build.py were fragile: one put pose
  offsets inside a comment, and `build` ran fine with them silently
  missing. Only `measure --pose` showed it.
- Update 1: `measure` reads only the main model, so the kit's feet had to be checked by capturing `run()`'s `gait.walk` result from `build.build("young")` (and from HEAD's build.py) in a script.

## Tips and tricks

- A long-footed animal sitting up (rabbit, hare, kangaroo-like): rear
  about the hip (`SEAT` = the hind legs' pivot) and turn the hind legs
  back by the body's tilt. Rearing about a point under the heels moves
  the hips and sinks the feet.
- A crouch that lowers the body must raise every leg by as much, or the
  feet sink (`FREEZE`).
- For forms, put the body in a dict of measures (`GEOM[form]`) and build
  poses from it with a size factor k for texel offsets. Pass the same
  dict to `texture.paint`, so height-based rules (ear tips, eyes, belly)
  fit every body.
- Scale the gait's `lift` with k: a kit's short thighs otherwise rise
  through its back.
- To check one coat cheaply, render `preview --camera ... --size 240x200
  --model <id>.bbmodel:<coat>` for each and compose them in one small
  sheet: one image instead of six.
- Update 1: stride grows about with sin(swing) / duty; swing 28 -> 38 at duty 0.25 took the bound from 1.05 to 1.43 blocks, then the clip length is stride / plan speed (0.195 s). Raising the head 0.2 k in the run kept the longer forepaw reach out of the skull (0.91, main 0.92); moving it forward did nothing.

## Problems found

- `docs/mobs/clips/ear_flick.md`'s example keys `twitch(0.05, -18)` for
  "back", but with +x tipping a part's top backwards (building.md), -18
  tips an upright ear forward. The squirrel and this rabbit use +18. A
  line about it is added to the note.
- `measure --pose` with `--model` of a form uses the main model's
  `POSES`, and prints figures that fit neither model.
- `check` on 2 models × 6 coats × blink took over 2 minutes; a
  foreground command timed out and went to the background.
- Update 1: none new; the forepaw-to-skull contact in the run is still marked CHECK by `joints`, as on main.
