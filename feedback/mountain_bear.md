# Feedback: mountain_bear

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1, model 15, texture 3, animated 4, variants 2

## What worked well

- Starting from `mobs/bear/build.py`: the part list, the rear and attack poses (`rot(..., about=HIND_HIPS)` with `Timeline(planted=...)`) and the walk's body motion carried over almost unchanged, so the animation stage was mostly new poses, not new machinery.
- `--questions-file` for vague notes ("more detailed", "way more details"): four concrete options with sizes turned a one-word note into a build list in one round, twice.
- `notes --options` after three rounds on the hump: two built models side by side ended a back-and-forth in one answer.
- `measure --pose <name>`'s "lowest y" per leg found every foot under the ground in the sleep and getting-up poses before the contributor saw them; tuning one angle at a time against it was quick.
- `gait.walk`'s result lines (slide, sink, overlap, socket travel) made the gallop's body motion a three-try search: `heave=0.3` alone kept every foot under 0.15 sink.
- `joints --animation` found the neck gap (up to 2.25 texels when the head goes down) that a hidden neck block, buried inside the skull, then filled.

Update 1: `check`'s warnings plus the issue made a complete list; `measure --animation`'s seam lines settled each loop section in one or two tries, and `measure --pose` showed the sleep poses with nothing but legs below the ground before `ground=True` was switched on.

## What did not work

- The contributor asked for much more detail (24 -> 61 boxes) and for no hump, against the style guide and the idea. One objection per point is right, but the guides give no line for how far a common mob may go; recorded under Contributor decisions in `behaviour.md`.
- `notes --resolve` refused a real change (a hind shank widened towards a straight side camera) as "nothing changed there"; `--force` was needed for a visible change.
- `joints --animation` takes over two minutes for the long one-shots (rear 4.2 s, wake_up 7 s): a scan of all animations has to run in the background.
- Notes written on an older build (two "more round" notes arrived after the change that answered them) each needed their own answer.

Update 1: a rebuild re-encoded all eight PNGs with unchanged pixels (`mountain_bear-png-reencoded.md`); the encodings were put back by hand. `joints` on the 17.4 s sleep and the other long one-shots again took minutes each, so it ran in the background.

## Tips and tricks

- A bear lying down with one-box legs: forelegs about 86 degrees forward with `pos(0, -1.5, 0)`, hind legs -90 back, body 4 texels down puts all paws at y 0 (`measure --pose lying`). On the way up, the body's tilt adds to the folded hind legs: key them at -100 so they stay at -90 to the ground.
- A front-down pose (chest dipping, rump up) about the hind hips: keep the dip small (4 degrees) and reach the forelegs well forward (50 degrees), or the paws sink 2 texels.
- A coat whose body ramp differs from the legs' needs a ragged fade (`p.y` against noise between y 4 and 8) and neighbouring tones on both sides of it; a straight edge at the body's bottom read as "two colours".
- Reusing ramps across materials (`boar_tusk` for pale claws, `bear_muzzle` as a blond body ramp) saved agreeing new ramps; clamp `break_up` results with `np.clip` to keep the texture at 16 colours, since `break_up` dithers past a rule's own clip.
- Keep every rotating fur plane in its own part with the pivot on its hanging edge: run, sleep and the shake could then move each plane with a lag without touching the geometry.

Update 1: the coastal bear's moved script was the template: its sleep timeline took the mountain bear's own poses unchanged. Put a loop section's ends where the fastest formula passes through the middle of its swing (the dig's rakes: kink 30 -> 2.7 degrees per second). Track a corner with `geometry.cube_matrices` to find which sign of a gesture is "back" and "out".

## Problems found

- `measure --model` takes only a file name in the mob's folder, not `options/a.bbmodel` (as in `golden_eagle-measure-model-only-in-mob-folder.md`); the two hump options could not be measured.
- `animations.toml` says `fall_asleep` loops "once", yet the sleep set ends in a held pose; with "once" the game must hold the last frame itself. Worth a line in `animating.md`.
- The `[run]` table is described in `layout.md`, but no merged mob's card has one yet, so there is no example of what the game side reads from it.

Update 1: the coastal bear's ear flick turns both ears inwards, its comment says out (`mountain_bear-ear-flick-sideways-sign.md`). The approved stretch pose put the forepaws 2.4 texels into the ground, against this note's own tip on front-down poses; `ground=True` now draws the legs up instead.
