# Clip notes from the coastal bear

What moving the coastal bear (2.5 blocks, 12 boxes, the bear's ecotype) to the layered animations
taught, per animation name, for the clip notes in `docs/mobs/clips/` once the branch is merged. Nothing
here was seen by the owner yet: all of it is from `measure`, `joints` and previews.

## breathe

- The bear's numbers carried over unchanged: `own_scale(anim, "body", x=1.01 + wave(0.01, 2.5),
  y=1.0033 + wave(0.0033, 2.5))`, 5 s, two breaths. On the 18-texel chest that is 0.36 texel. The
  belly is a box of the body, not a part, so it swells with the chest and `own_scale` needs no
  hand-written loop. `joints`: the legs go 0.04 texel deeper into the body at the top of a breath.
- From the old idle (1.2 % over 2 s, height half the width): slower, wider, height a third.

## sway

- The bear's: `x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3)` on the head. The old
  idle swung 9 degrees of yaw plus 2; cut to the table's 6 plus 1.5. `joints`: the skull's lower
  corner comes 0.71 texel into the chest at the widest yaw, the gap to a foreleg 0.4.

## ear_flick

- The sign of "back" is the ear box's: the coastal bear's ear stands on its back lower edge, and
  `rot(18)` moves its top front corner 0.67 texel towards the tail, `rot(-18)` 0.57 towards the
  snout. The old idle (and the bear's gesture) used -18, a flick forward; this one uses
  `x=twitch(0.05, 18), z=twitch(0.05, 10 * sign)` with sign +1 on the right ear (out, +x). Check it
  by tracking a corner with `geometry.posed_quads`, not from the example's signs.

## sleep

- The three old clips end to end as one action of 17.4 s: lying down to 2.55 s, asleep to 9.6
  (loop section 3.0 to 9.0, two breaths of 3 s), waking and looking round 10.6 to 12.2, getting up
  12.2 to 14.35 (the hurry stretch, `least = 1.2`), the stretch to 16.1, the shake from 16.15.
- The old wake-up looked round while the front was already coming up (the look ran 0.8 s into
  getting up). The look now ends before getting up starts, so the stretch is the getting up alone;
  the way out is 0.8 s longer.
- The old lying-down and getting-up put the feet 3.2 to 3.3 texels below the ground halfway.
  `Timeline(ground=True)` instead draws the legs up into the body, by 3.2 (fore) and 3.3 (hind)
  texels at the worst moment (`.lifted`); the body is not lifted. Feet then stay within 0.03.
- A breath as a rise of the body (`body` position y, 0.15 texel) under `ground=True`: where the
  body sinks, the folded legs are drawn up a little, so the seam showed a kink of 0.28 texel per
  second on a hind leg. Phasing the breath so both loop ends lie at the top of a breath
  (`wave(0.15, 3, 0.25)`) took it to 0.11 (the body's own).

## pounce

- The wait over the water is the loop section, one scan of the head each way
  (`between(wave(6, 1.1), 0.5, 2.0)`), `[0.75, 1.85]`. The old wait held 1.2 s, too short for one
  full period inside the fades: lengthened by 0.3 s, everything after it shifted, the clip 4.0 ->
  4.3 s. Seam jump 0.007 degree, kink 2.6 degrees per second; `[0.7, 1.8]` kinked 5.1.
- Claims the head: low over the water, then plunging to bite.

## eat_ground

- The coastal bear's own (the catch held under the right paw) kept. The loop section is the
  chewing nods (`wave(3, 0.3)`), not the tearing, which comes once before them. The kink depends a
  lot on where in the nod the ends fall: `[2.0, 2.9]` 9.5 degrees per second, `[2.1, 2.7]` 1.9,
  `[1.95, 2.85]` 1.7 (but that end sits on the fade's edge). Try a few ends with `play` and
  `measure` before settling.

## rear

- As the bear's: the keyed look side to side (14 degrees of yaw) went, the game turns the head; the
  loop section `[1.25, 2.45]` is one burst of sniffs, seam jump 0.07 degree.

## attack

- The bear's claims and mark carried over: ears claimed (laid back throughout), `marks = { hit =
  0.68 }` at the swipe's arrival. The swipe itself unchanged.

## run

- The coastal bear's gallop kept (head level, as its behaviour says, where the bear's is low). The
  card's `[run]` table gone: the stride read from the keys is 1.394 blocks, the table said 1.39.
  Slide at most 0.08, sink at most 0.10 texel, on the old form the same.
