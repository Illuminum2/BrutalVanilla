# Clip notes from the capercaillie

What the capercaillie (bird rig, 0.8 blocks long, a ground-living grouse) taught, one heading per
animation, for `docs/mobs/clips/<name>.md`. None of it is approved by the owner yet: it was made in an
autonomous pass and checked with `measure`, `joints` and `check` only.

## breathe

- First bird made as an ambient: `own_scale(anim, "body", x=1.015 + wave(0.015, 1.0))` in a 2 s loop,
  one breath a second, 0 to 3 % wider (0.18 texel on a 6-texel body); width only, the small-animal
  row of *Ambients* with the bird row's "fast and small".
- No `sway`: a bird holds its head still. The old idle's head nod (1.5 degrees), tail stir
  (2 degrees over 8 s) and wing stir (1.5 degrees over 4 s) were dropped, not made into gestures:
  none of them is a flick with a moment you can name.

## graze

- A bird pecking from the ground cannot reach it with the head alone: a head turned 32 degrees (the
  old idle's peck) left the beak 5 texels above the ground. The body tips forward 26 degrees about
  its own pivot, which lies on the legs' hip axis, and the legs turn back by the same 26 so they
  stay upright without `planted`. Head -22 in the pose, the peck -32 on top: beak 0.35 texel above
  the ground at the bottom of a peck.
- The head goes 0.4 texel forward with the tilt (`pos(0, 0, -0.4)`): without it the head sank 1.22
  texels into the breast at the bottom of the peck; at 0.6 forward a 0.61-texel gap opened at the
  back of the head when it looked up. 0.4 gives 0.9 texel in, 0.36 out.
- On a form, key the stance from the form's own head: the hen (head pivot as high, beak 2 texels
  shorter) stayed 1.17 texels above the ground at the cock's 26 degrees. `forage_tilt()` in
  `build.py` tips the body from 26 degrees on, a degree at a time, until the beak at the bottom of a
  peck is within 0.4 texel of the ground (from the beak box and the two pivots): cock 26, hen 35
  (beak 0.35 and 0.33 texel).
- The loop section is two pecks with a look up between them (head +20 for 1 s), 1.0 to 5.0 s; each
  peck and each look is a `sin²` pulse, so both ends of the section are still and the seam jump
  is 0.03 degree. It claims the head (the game would otherwise turn it while it pecks).

## display

- The loop section is one period of the slow turn (`wave(8, 1.6)` on the body's yaw). The old clip
  held for 1.6 s with fades of 0.15 s, so no whole period fitted between the fades; the hold was
  made 0.5 s longer (clip 4.0 -> 4.5 s) and the section put at 1.75 to 3.35 s.
- With the legs planted, the fitted leg rotations missed the seam limit by their fit error (0.224
  degree against 0.2); `Timeline(..., tolerance={"rotation": 0.1})` brought it to 0.02.
- The spread is keyed from the plates' own rest yaw (each plate turns on by its rest yaw, so the fan
  opens to twice its rest width) and the tail's lift from its rest tilt (to stand at 90 degrees),
  so one script fits the hen, whose tail is shorter and narrower: her plates stand 3 and 9 degrees
  apart, so they open only to 6 and 18 and her tail rises without fanning (the brief: "the tail part
  exists, it only does not fan").

## take_off

- 1.25 s: crouch (0.3 s; the body 0.8 lower and the legs drawn 0.8 texel up into it, so the feet stay
  put), push (0.5 s; body 1 texel up, wings up to 40), then the burst.
- It ends in `fly`'s first frame and moving as `fly` moves there: the wing beat is
  `size(t) * sin(2 pi (t - length) / FLAP)` with `size` 25 from 0.95 s (fly's amplitude), and
  `fly`'s own motion of body, head and tail is faded in on top as `smooth(t) * (fly(t - length) -
  fly(0))`, which is zero at the end. `check` compares the last frame with `fly`'s first.
- A beat larger than its base angle drives the wing into the body (45 degrees on a base of 30: 1.04
  texels in). Keep the amplitude under the base while the beat is big.

## fly

- Unchanged; `[play] fly = { claims = ["wing_right", "wing_left"] }`. Its formulas are module-level
  functions now, so `take_off` and `land` can end in and start from it exactly.

## land

- 1.5 s from `fly`'s first frame: `fly`'s motion fades out over 0.3 s (`(1 - smooth(t)) * (fly(t) -
  fly(0))`) while the wing beat grows from fly's 25 to 40 degrees and stays in phase with it; two
  braking strokes with the body tipped up 25 degrees (its pivot is on the hip axis, so the legs swing
  forward 25 with it) and 1.5 texel up, touchdown at 0.8 s, a dip of 0.8 texel (legs drawn in, as in
  the crouch), rest at 1.4 s. The fan spreads half its rest yaw while braking.

## sleep

- A grouse roosts sitting on its belly: the body goes down by the height of its lowest box above the
  ground (2 texels; read from the model, so it fits the hen; read it from the body's own boxes:
  `Part.boxes()` includes the legs', which made it 0 and left the bird standing in the first
  version) and the legs go up into it by the same,
  so the feet stay where they were and end hidden inside the body. No `ground=True` needed, and none
  of its silent lifting.
- The head drawn into the shoulders: `rot(-6) + pos(0, -0.8, 0.6)`. At `pos(0, -1, 1)` it went 1.27
  texels into the breast.
- 9.2 s: settle 0 to 1.3 (ease in, head 0.3 s and tail 0.2 s late), asleep 1.6 to 5.6 (two breaths
  of 2 s, the body 2 % wider and the head 1 degree up with each), head up 6.0 to 6.6, getting up
  6.8 to 8.2 (the hurry stretch, `least = 0.5`), a rousing shake 8.2 to 9.0 (period 0.15 s, dying
  away over 0.8 s, head first, wings 0.04 s and tail 0.08 s later).
