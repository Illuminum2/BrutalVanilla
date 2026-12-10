# Clip notes from the golden eagle (update 1, animations moved to layers)

What this mob taught, per animation name, for the clip notes in `docs/mobs/clips/` after the merges.
Not yet seen by the owner on the review page: the update was made without the page.

## breathe

- **First bird** (golden_eagle, 2026-12): one breath in 1.2 s, the body's width 0 to 3 %
  (`1.015 + wave(0.015, 1.2)`, 0.18 texel on a 6-wide torso), loop 2.4 s; width only, as the rig table
  says for birds. Not seen in the game yet.
- **Wings folded by a rest rotation** (golden_eagle): `own_scale` writes the inverse on each child's
  own x, which for a wing turned (0, -90, 90) is its length, not the body's width. Write the breath by
  hand: the body's scale, the inverse on the children turned about x only (head, tail), and leave the
  folded wings alone so they ride out on the flanks with the body (`mobs/golden_eagle/build.py`).
- **Legs at the root** (golden_eagle): no gait claims the body then, so the breath would play on in
  the walk and in flight, where the body's width stretches spread wings. Add `"body"` to the gaits'
  claims in `[play]`.

## sleep

- **A bird asleep perched** (golden_eagle, 19.3 s): way in 0 to 3.2 s (the weight shifts from foot to
  foot, `wave(2, 0.7)` of roll, a nod that catches itself, then the body settles 1.4 texels onto the
  legs, puffed 5 %, head 1.7 texels into the shoulders); loop section 3.6 to 9.6 s, two breaths of
  3 s (`wave(0.015, 3)` width, 0.12 texel of rise, the head 1 degree), one tail flick of 5 degrees
  inside it; waking 10.0 to 12.5 s (the head half out, looking round 28 degrees each way over 1.6 s);
  standing up 12.5 to 13.3 s, the hurry stretch (`least = 0.4`); then the old wake-up's stretches of
  one wing and leg, both wings arched, and the rousing shake (period 0.16 s).
- **Three clips into one** (golden_eagle): the old `wake_up` lifted the head and looked round while
  the body was rising, so no stretch held the getting up alone. Hold the half-woken pose for the look
  round, then rise: the hurry stretch starts after it.
- **Wave phases when a clip's part moves later in time**: `wave(a, p, phase - shift / p)` keeps an old
  clip's wave exactly when its times move by `shift`.
- **Loop-section tolerance**: `Timeline(..., tolerance={"rotation": 0.1, "position": 0.01,
  "scale": 0.001})`; the seam jumped 0.04 degree and 0.006 texel.

## mantle

- **Way in through the wings raised** (golden_eagle): blended straight from the folded rest to the
  wings spread low over the prey, the inner wing passed 2.5 texels through the body. Through
  take_off's `RAISED` (wings up and out, 0.35 s) and then down onto the prey (0.65 s) the worst is
  1.18, the same as the approved glide. A throwaway sweep of candidate middle poses with
  `joints.pose` and `joints.Contact` found it in seconds.
- **Loop section** 1.4 to 5.4 s: two waves of the wings' own drift, `wave(2, 2)` on rotation z,
  faded in with `between` 1.0 to 5.8 s; the first try had the loop's end inside the fade-out and the
  seam jumped 0.5 degree.
- **The keyed head turns go**: the old mantle "looked round" with keyed snaps; the game looks now.

## preen

- **Loop section on the nibbling** (golden_eagle): `wave(6, 0.25)` on the head's pitch, the beak in
  the chest feathers; the loop 0.625 to 1.375 s, three nibbles. With the ends at zero crossings of
  the wave the seam's kink is 0; with the ends at 0.7 and 1.45 s it was 40 degrees per second.

## eat_ground

- **Loop section on one bite and pull** (golden_eagle): the bite, two tugs and the pull up and back
  repeat every 1.2 s; tug period 0.22 -> 0.24 s and the second bite 0.05 s later so every period (tug
  0.24, head roll 0.4) divides the cycle. Loop 0.84 to 2.04 s, at zero crossings of the tug: kink
  7.7 degrees per second (43 at 0.8 to 2.0 s).
- **The look round after swallowing goes**: 24 degrees of keyed yaw; the game looks.
- **Claims**: the head only, as a graze.

## stoop

- **It ends in fly's start pose** (golden_eagle): the old stoop ended with the feet swung forward
  (the legs 135 degrees off the flight's tuck). After the strike it now pulls out into the glide pose
  in 0.55 s, the legs 0.1 s late; 2.4 -> 3.0 s.
