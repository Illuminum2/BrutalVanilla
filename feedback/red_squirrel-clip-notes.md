# Clip notes from the red squirrel (update 1)

What the red squirrel's move to the layered clips taught, one heading per animation name, for the
clip notes in `docs/mobs/clips/` (written here because many branches move at once).

## breathe

- **Small row** (red squirrel, 2026-12): `own_scale(anim, "body", x=1.02 + wave(0.02, 0.8))` in a
  1.6 s loop: one breath in 0.8 s, the 4-texel torso 0 to 4 % wider (0.16 texel). Width only: the
  tail sections hang from the body with a rest rotation about x, so an inverse scale in x stays exact
  on them while one in y would not; the torso is 3 texels high, so a third of the width (1.3 %) would
  be 0.04 texel and show nothing anyway.
- A coat's part that hangs from an ear (the winter tufts) is no trouble for `own_scale`: only the
  body's direct children are held still.

## ear_flick

- **Upright plane ears** (red squirrel): `x=twitch(0.05, 20, 0.25)` tips an upright ear back (+x
  moves the tip towards the tail; checked in a side view), `z=twitch(0.05, 10 * sign, 0.25)` with
  sign -1 on the right ear rolls it out (the bison's sign; checked in a front view). The old idle's twitch was `x=-20`, forwards: the vocabulary
  says back, so the sign was turned. 0.25 s of motion in a 0.4 s clip: a small nervous animal flicks
  faster than the bison.
- `joints`: 0.13 texel into the skull at the peak, nothing to fix.

## tail_swish

- **A tail that flicks up, not sideways** (red squirrel): the squirrel's alarm flick runs up the
  three tail sections in pitch, each 0.05 s after the one below and larger
  (`twitch(0.05 + 0.05 * i, -14 - 6 * i, 0.35)`), with a second smaller wave `twitch(0.55, -8, 0.3)`
  on all three; 0.9 s, `every = [4, 12]`. The vocabulary's "to one side and back" does not fit it;
  it was kept under this name as the brief asked
  ([red_squirrel-tail-flick-is-no-swish.md](red_squirrel-tail-flick-is-no-swish.md)).

## alert

- **Sitting up to watch** (red squirrel): the old idle's sit-up (`SIT`, body 55 degrees about the
  hind hips, `planted` hind legs, `overshoot` 0.06, tail sections lagged 0.08 to 0.16 s) in 0.4 s,
  held still as the loop section (0.8 to 1.6 s), down in 0.4 s, then a stamp of the right front foot.
  The idle's keyed head turns (35, -30, 10 degrees) went: the game looks. The head is left unclaimed
  for that; body, legs and the tail section the sitting pose holds are claimed.
- **A stamp through the ground** (red squirrel): a box leg swung back 18 degrees about its hip sinks
  its toe by `L cos + c sin - L` = 0.16 texel (L 3, c 1); the old idle had that. A lift of the leg's
  position, `0.8 * sin(pi * u)` over the twitch's 0.25 s, keeps it at -0.01. `measure` at the default
  8 frames cannot see a 0.25 s stamp: use `--frames 300`.

## eat_held

- **From a loop to an action** (red squirrel): way in 0.5 s from rest to the sitting `EAT` pose (tail
  lagged), the old loop's nibbling formulas `between(..., 0.7, 3.5)`, loop section 1.0 to 3.0 s (the
  paws' period 1.0 s and the tail tip's 2.0 s both divide it), way out 0.5 s. Seam jump 0.07 degree,
  kink 7 degrees per second on an ear's 2-degree, 0.25 s nibble wave (probably the fit at its fastest point near the
  seam; too small to see).

## bury

- **The digging as the loop section** (red squirrel): the scraping paws (`wave(30, 0.3)`) and the tail
  tip (`wave(6, 0.6)`) both fit 0.6 s; the section 0.6 to 1.2 s starts after the pose (0.35 s) and the
  fade-in (0.4 + 0.15 s). With `tolerance={"rotation": 0.1, "position": 0.01}` the seam jump is
  0.06 degree.

## sleep

- **Three clips into one** (red squirrel): the old `fall_asleep` (2.8 s), `sleep` (6 s loop) and
  `wake_up` (6.6 s) in a row, the way out starting at 9.0 s. 9.0 is a whole number of every period in
  the way out's formulas (look round 0.9 s, shake 0.2 s) and of the breath (3 s), so the old formulas
  keep their phase without shifting them. Loop section 2.7 to 8.7 s, two breaths, after the curl has
  arrived (2.3 s) and the breath has faded in; the breath fades out by 9.0 s. Hurry stretch 11.4 to
  12.55 s, from the end of the waking look round to standing at rest, `least` 0.5 s.
- `joints` lists CHECK lines that the poses had before the move: the hind feet set apart under the
  ball (1.6 texel between the legs), the ears lying back under the folded tail tip (1.2 texel), the
  head 1.5 texel into the front legs at 0.4 s into waking.

## climb

- **No looking in a gait** (red squirrel): the old climb keyed `head` yaw `wave(15, 1.2, 0.25)`, a
  look round; it went, the game turns the head. The climb's legs grip in place and do not step, so it
  has no stride and no speed at which the feet match the bark.
