# Feedback: reticulated_giraffe

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1, model 0, texture 3, animated 0, variants 0

## What worked well

- `measure --pose` and its lowest point made the drink pose a matter of
  three numbers (neck -120, -112, -106 until the muzzle was at y -0.3);
  no picture was needed to get the reach right, only to see the head's
  direction.
- `gait.walk` with a custom lateral table gave clean feet at once (slide
  at most 0.08 texel walking, 0.16 galloping), legs with shin parts
  included.
- `notes --options` with two `.bbmodel` files settled the back-slope
  question in one round (the contributor took A and asked for it a
  little lower).
- `build --compare` after the rump change said the texture stayed on 20
  of 24 cubes, so only the changed cubes needed a look.

## What did not work

- `joints --animation` on the 20 s sleep and the 7 s drink took over two
  minutes each and hit the shell's timeout; one run per animation, with
  a long timeout, is the way.
- `measure --model` takes a model file name in the mob's folder only, so
  an option model in `options/` could not be measured; I computed option
  B's numbers by hand.
- The contributor approved the model 9 seconds after the hand-over; the
  wall between chest and rump only came up in the texture stage. A
  `check` warning for a large box face exposed above a lower neighbour
  (here the chest's back, 10 x 5 texels) would catch it in the model
  stage.
- The worktree had no `.venv`; running the main checkout's venv from it
  works but prints a `sys.prefix` warning on every command.

## Tips and tricks

- Gait update (#253): every `wave` in the run already used `RUN_TIME`, so re-timing the gallop was one constant; a long-legged gallop keeps its stride and only shortens the cycle (1.0 to 0.7 s), still under 1.5 strides a second.
- A two-box body whose back slopes: put the rear box in a part of its
  own, its pivot at its front top level with the front box's top, and
  pitch it down; no wall shows and the belly stays nearly level.
- A neck that curls back to the rump: yaw its base 180 degrees instead
  of pitching it over, so the head stays upright (now in the sleep clip
  note).
- A reticulated or other polygon pattern: a 3D Voronoi over jittered
  seeds, lines where the second-nearest seed is almost as near as the
  nearest, widening the line down the legs for stockings.
- A splayed stance: roll the upper leg out, roll the shin back by as
  much, and pitch the body down about the hind hips by the leg's
  shortening.

## Problems found

- A free mob issue without its idea file blocked `claim`
  ([reticulated_giraffe-issue-without-idea.md](reticulated_giraffe-issue-without-idea.md)).
- While the giraffe sinks to lie down (2.1 to 2.5 s) the folded hind legs
  pass up to 2 texels into the chest's underside; the contributor saw it
  in the hand-over and approved.
- The young form shares the bull's animations, so with its shorter neck
  its muzzle stops about 10 texels above the ground in `drink`.
