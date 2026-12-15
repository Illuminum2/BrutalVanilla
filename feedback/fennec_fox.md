# Feedback: fennec_fox

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (two questions), model 1, texture 5 (a ramp question, two side-by-side choices on the ears), animated 0, variants 0

## What worked well

- Update 1: (run timing for #253) the #269 selector check, `measure --animation run` and the play data's stride answered the whole update in numbers; the contributor shipped without notes.

- `measure` and `joints --sweep` in the model stage: the model was planned and checked in numbers (nose to rump
  11, back 7, about 2x the real fennec as the skunk) and needed one round.
- `gait.walk`'s overlap warning caught a swing of 25 degrees overlapping the fore and hind legs of a side on a
  7-texel body before the reviewer saw it; `measure --animation walk` then showed slide 0.02 and sink 0.02 texel.
- `notes --options` with `--letters`: the contributor decided the ear shape and the ear colours in one click each.
  Building the options with a parameter on `build()` (`pointed_ears`, `pink_ears`) and a throwaway script that
  saves both kept the main model untouched.
- Painting the inner ear by a rule on `p.x` and `p.fx` instead of a template carried over unchanged to the option
  with a split ear box and to the kit's shorter ear.
- `Sheet.warnings` refused the first ear template because its bottom row lay inside the skull.
- `measure --pose` listing the boxes that go through each other made the curled sleep pose quick to settle in a
  few rounds of numbers, with one picture at the end.
- `check` caught a sleep loop section that did not close (body scale 0.03) and named the fix.

## What did not work

- Update 1: the half-bound reused the walk's 18 degree swing, which the walk needs (fore and hind leg of a side 3 texels apart) but the bound does not (those legs swing half a cycle apart); the run got a swing of its own.

- `sway` was in the approved concept although small mobs get none
  ([fennec_fox-concept-sway-small-animal.md](fennec_fox-concept-sway-small-animal.md)); I dropped it in the
  animation stage and said so on the page.
- The inner ear was first painted on the wrong edge: which side column 0 of a front face is was not written
  down ([fennec_fox-front-face-columns.md](fennec_fox-front-face-columns.md)).
- Lagged parts in timelines failed the build one at a time ("arrives at 3.16 s, outside the animation", "would
  arrive at 7.6 s before leaving"): six builds to fix five clips. One run that listed them all would have saved
  rounds.
- `joints --animation` marks parts that only touch at rest as gaps, in every clip, and took over 100 s on the
  sleep ([fennec_fox-joints-incidental-contacts.md](fennec_fox-joints-incidental-contacts.md)).
- I tried to write the new ramp `fennec_fur.hex` before asking the contributor; the agent harness refused it, as
  the agent guide says. The `mob-texture` skill says "agree it with the contributor" but not that the ramp file
  must wait for that answer; I asked on the page and wrote it after the yes.
- A reference image the contributor attached looked like another project's art. I took the idea (a pink inner
  ear) and offered it from an existing ramp, and said on the page why I did not use its colours; the contributor
  kept the original. Nothing in the guides says what to do with such a picture.

## Tips and tricks

- Update 1: stride is about 2 * leg * tan(swing) / (16 * duty); swing 18 -> 30 and duty 0.30 -> 0.25 took the bound from 0.66 to 1.32 blocks, then the clip length is stride / plan speed (0.21 s).

- A narrow body (4 texels wide) with 2-wide legs puts the left and right legs against each other; 1-wide legs
  (1 x 4 x 2) keep them apart and read as the thin legs of a small fox.
- On a body 7 texels long with the fore and hind legs 3 texels apart, 18 degrees of swing is the most a walk or a
  half-bound takes without the legs overlapping.
- A curled sleep on one-box legs: fold the legs under the body (front `rot(-85)`, hind `rot(85)`, pushed up into
  it) so they are hidden, and move the tail's pivot out beside the body (`pos(-3, -1, 0)`) before sweeping it
  round to the nose.
- A form that keeps the body, legs and pivots of the main model needs no change to any animation: the kit only
  changes the skull, ears, muzzle and brush, and the eye template's row follows the skull's height.
- To build option models, call `build()` from a throwaway script with `importlib` and the `tools` folder on the
  path, then `model.save("options/a.bbmodel")`.

## Problems found

- Update 1: `joints --animation run` marks the forelegs' 'gap' to the loin (0.63 -> 0.99 texel), though they do not touch it at rest (contact 0); the chest joint stays closed.

- `ascii` has no `--model`, so a form's or an option's texture cannot be read as text
  ([fennec_fox-ascii-no-model.md](fennec_fox-ascii-no-model.md)).
- `docs/mobs/clips/ear_flick.md` keys the flick as `x=twitch(0.05, -18)` and calls it "back", while the building
  convention says +x tips a part's top backwards; the lynx's build uses +16. Either the note's sign is for
  sideways ears (the bison's) or it is wrong; I used +18.
- The Commons rate limit (HTTP 429, "is this machine offline?") hit `refs --add` twice in a row; already in
  `alpine_ibex-refs-rate-limit-message.md`, retrying once worked.
