# Clip notes from the bear (update 1)

What the bear taught, per animation name, for the clip notes in `docs/mobs/clips/` once the
branches are merged. Nothing here was seen by the owner yet: all of it is from `measure`,
`joints` and previews.

## breathe

- Bear (2.1 blocks, large row): `own_scale(anim, "body", x=1.01 + wave(0.01, 2.5),
  y=1.0033 + wave(0.0033, 2.5))` in a 5 s loop, two breaths; 2 % of the 14-texel width is
  0.28 texel. The ruff and the flank fringes rock 1.5 degrees with it, a twentieth of a
  period late. From the old idle (1.2 % over 2 s, height half the width): slower and the
  height down to a third, as the ambients table asks.

## sway

- Bear: `x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3)` on the head only; the
  old idle swung 9 degrees of yaw, cut to the table's 6. The ruff hangs from the body, not
  the head, so it stays out of the sway.

## ear_flick

- Bear: the old idle's flick kept, `x=twitch(0.05, -18), z=twitch(0.05, 10 * sign)`, 0.4 s,
  `every = [3, 10]`. The old idle's small follow of the other ear (-6 degrees) went: a
  gesture is one ear.

## run

- Bear: the bison's gallop table, swing 18, `body_motion(heave=0.3)`, 0.6 s: slide at most
  0.05 texel, sink at most 0.13, stride 1.16 blocks. Head low as a constant offset
  (`-8 + wave(-4, 0.3, -0.05)`), ears back -18, the neck ruff streaming forward-up at 60
  degrees so the swinging forelegs miss it.
- `joints` flags the legs going up to 1.5 texels into the body at the ends of the swing;
  the approved walk shows 1.2 and the bison's run 1.35, so this is the box leg's swing, not
  a fault of the clip.

## sleep

- Bear lying on its belly with one-box legs: body `pos(0, -7, 0)`, forelegs `rot(90)` (at 88
  they sank 0.35), hind legs `rot(-90)`, the head `pos(0, 3, -1)` so the skull rests on the
  forepaws instead of in them. The belly is then 2 texels above the ground, the legs flat.
- Getting up front first: the body `rot(26, about=HIND_HIPS)` lifts the shoulders by
  sin(26) x 16 = 7 texels, back to the forelegs' length; the forelegs at -26 stand straight,
  the hind legs at -116 stay flat. `ground=True` then keeps every foot within 0.09 texel.
- Way out in parts: waking and looking round 10.4 to 12.8 s, getting up 12.8 to 15.8 (the
  hurry stretch), the stretch of the forelegs with the yawn 16.1 to 18.2 (forelegs `rot(28)`
  with the body only 1.5 degrees down: more pitch sinks the paws), the shake from 18.5.
- No place for a neck ruff between folded forelegs: whichever way it folds, the plane
  passes through the legs (`joints`: 3 texels). It is folded up against the chest, hidden
  inside the leg boxes.

## attack

- Bear: unchanged swipe from four legs (half up onto the hind legs, slam down 3 texels
  forward); `marks = { hit = 0.68 }`, the slam's arrival; ears claimed (laid back for the
  whole strike); no `travel`, since body and legs move and the bear stands for it.

## rear

- Bear: the loop section is one burst of sniffs in the hold, `[1.25, 2.45]`: both ends lie
  after the last lag (0.2 s) has arrived and between the two bursts, where `between` is 0.
  The old keyed look side to side went: the game turns the head.
- A hold fitted at the default 0.5 degree misses the seam limit of 0.2 (0.25 here);
  `tolerance={"rotation": 0.1, "position": 0.01}` closes it.

## eat_ground

- Bear, food held down between the forepaws: body `rot(-3, about=HIND_HIPS)`, forelegs
  `rot(8)`, head `rot(-40) + pos(0, -1.5, -2.5)`; hind legs planted and `ground=True`, which
  draws the forelegs 1.2 texels into the chest (a bent elbow). Every degree of pitch on a
  14-long body costs about 0.3 texel of leg.
- The tear: `6 * max(0, sin(2 pi t / 0.8)) ** 3` on the head's pitch, a quick pull up and
  down again, with chewing nods `wave(1.5, 0.4, 0.25)` and a shake `wave(5, 0.8, 0.1)` of
  yaw; loop section `[1.2, 3.6]`, three tears. Head claimed.

## rub

- New name for this bear. Up on the hind legs at 75 degrees about the hind hips (the rear's
  55 is too upright for leaning back), the back facing a trunk about 18 texels behind the
  origin. The rub: body roll `wave(5, 1.6)` and bob `wave(0.6, 0.8, 0.25)` texels, hind legs
  planted (they stay within 0.01 texel); head and forelegs roll after it. Loop `[2.0, 5.2]`,
  two rubs. Claims everything the far pose moves.

## climb

- New for a large mob. The body upright, `rot(82, about=HIND_HIPS) + pos(0, -1, 0)`, the
  belly to the trunk; the legs, hanging in the body's frame, then point at the trunk: forelegs
  `rot(18)` reach up, hind legs `rot(-12)` grip below. Forelegs reach in turn (`wave(16, 2.0)`
  at phases 0 and 0.5), the hind legs push after them (0.15 and 0.65), the body heaves 0.8
  texel twice a cycle. 2 s a cycle, about 0.3 blocks per second.
- The neck ruff is again in the way of the forelegs; folded up against the chest it
  touches the skull instead (1.9 texels, hidden).
