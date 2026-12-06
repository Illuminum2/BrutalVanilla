# Clip notes from the mountain bear (update 1)

What moving the mountain bear (2 blocks, 61 boxes with many hanging fur planes, the bear's ecotype)
to the layered animations taught, per animation name, for the clip notes in `docs/clips/` once
the branch is merged. Nothing here was seen by the owner yet: all of it is from `measure`, `joints`
and previews.

## breathe

- The bear's numbers carried over: `own_scale(anim, "body", x=1.01 + wave(0.01, 2.5),
  y=1.0033 + wave(0.0033, 2.5))`, 5 s, two breaths; 2 % of the 14-texel chest is 0.28 texel. The
  ruff, the belly fringes and the flank fur rock 1.5 degrees with it, half their walk lag late
  (the old idle rocked them the same, at 2 s).
- Fur planes hanging from the body are counter-scaled by `own_scale` and stay where they are: the
  chest comes 0.14 texel through the flank fur at the top of a breath (`joints`). Too small to
  write the loop out by hand; on a wider plane over a wider swell it would not be.
- From the old idle (1.2 % over 2 s, height half the width): slower, a little wider, height a
  third.

## sway

- The bear's: `x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3)` on the head; the old
  idle swung 9 degrees of yaw plus 2, cut to the table's 6 plus 1.5. `joints`: the cheek fur
  planes come 0.69 texel into the chest at the widest yaw, the skull 0.55; no gap.

## ear_flick

- `x=twitch(0.05, 18), z=twitch(0.05, 10 * sign)` with sign -1 on the right ear, 0.4 s,
  `every = [3, 10]`. The ear (3 x 2 x 1 with a 1-texel step on top) stands on its back lower edge:
  `rot(18)` moves the tip 0.95 texel towards the tail, `rot(0, 0, -10)` 0.53 out on the right
  ear. The old idle's -18 flicked it forward. Check both axes on the model; the coastal bear's
  sideways sign turned out to flick inwards (`mountain_bear-ear-flick-sideways-sign.md`).
- The old idle's small follow of the other ear (-6 degrees) went: a gesture is one ear.

## sniff

- From the old idle's scenting (nods of 3 degrees at 0.4 s with the head drifting): 1.2 s,
  `6 * sin(pi t / 1.2) ** 2` on the head's pitch with `between(wave(3, 0.4), 0.2, 1.0,
  fade=0.1)`, two nods. `every = [6, 20]`.
- A lift of 8 degrees (with the nods 11 at the top) took the skull's underside 0.55 texel off
  the forelegs' tops (`joints`); 6 stays under half a texel. A bear's head sits low between the
  shoulders, so it has less room to lift than a boar's.

## dig

- The old dig raked (`wave(26, 0.6)` on each foreleg, half a period apart) with nods and one
  pull of the head after them, with no still moment to loop. The loop section now holds four
  rakes, the nods and the pull, `[0.9, 3.3]`; the hold is 0.4 s longer (4.0 -> 4.4 s).
- Where the seam falls in a fast swing matters: ends at 0.8 and 3.2 s (the rake a third of the
  way through its swing) gave a seam kink of 30 degrees per second on a foreleg, ends at the
  rake's extremes the same; ends where both forelegs pass through the middle of their swing
  (`[0.9, 3.3]`) 2.7. Try a few ends with `measure`.
- Claims the head and the forelegs, as the badger's dig: the nose down and the raking are the
  point, and a `sniff` lifting the nose over it would not be digging.

## rear

- As the bear's and the coastal bear's: the keyed look side to side (14 degrees of yaw) went, the
  game turns the head; the loop section `[1.25, 2.45]` is one burst of sniffs, fitted with
  `tolerance={"rotation": 0.1, "position": 0.01}`: seam jump 0.07 degree, kink 0.3 degrees per
  second.

## eat_ground

- Unchanged poses; the loop section `[2.1, 2.7]` is two chewing nods (`wave(3, 0.3)`), as on the
  coastal bear (same timings): seam jump 0.04 degree, kink 1.9 degrees per second. Head claimed.

## attack

- The bear's claims and mark: ears claimed, `marks = { hit = 0.68 }` at the swipe's arrival. The
  swipe itself unchanged.

## sleep

- The three old clips end to end as one action of 17.4 s, on the coastal bear's times: lying down
  to 2.6 s, asleep to 9.6 (loop section 3.0 to 9.0, two breaths of 3 s as a rise of the body by
  0.15 texel, phased so both ends lie at the top of a breath), waking and looking round 10.6 to
  12.2, getting up 12.2 to 14.4 (the hurry stretch, `least = 1.2`; the longest fur lag is 0.2 s),
  the stretch to 16.1, the shake from 16.15. Seam jump 0.003 degree, 0.002 texel.
- The old wake-up looked round while the front was already coming up; the look now ends before
  getting up, so the stretch is the getting up alone, and the way out is 0.8 s longer.
- The old clips put the paws up to 3.3 texels into the ground (hind legs halfway down) and the
  approved stretch pose 2.4 (forepaws, body -9 degrees with the forelegs at 32). `ground=True`
  draws the legs up into the body instead, by 2.4 (fore) and 3.3 (hind) texels at the worst
  (`.lifted`); the mob is not lifted. No foot below -0.15 in 348 frames.
- Claims everything the clip keys: body, head, legs, tail, ears and the hanging fur (ruff,
  collars, flank fur, fringes) that the shake and the lying pose move.

## walk, run

- Keys unchanged; the card's `[walk]` and `[run]` tables went. Read from the keys: walk 0.46
  blocks a cycle (the table 0.455), run 1.18. Walk slide 0.02, sink 0.01; run slide at most 0.09,
  sink 0.13 texel; both begin with the left hind foot.
