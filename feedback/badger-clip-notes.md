# Clip notes from the badger (to fold into docs/mobs/clips/)

From moving the badger (1.61 blocks long, quadruped, short 3-texel legs) to layered animations,
2026-12-06. One heading per animation name.

## breathe

- Badger (medium row, 1.61 blocks): `own_scale(anim, "body", x=1.012 + wave(0.012, 2.0), y=1.004 +
  wave(0.004, 2.0))` in a 4 s loop: 0 to 2.4 % wider (0.24 texel on its 10-texel body), one breath in 2 s,
  height a third. The flank fur planes (`fringe_*`) rock 1.5 degrees with it, phases -0.15 and -0.2.
  Feet stay within 0.01 texel of the ground.

## sway

- Badger: kept small because the nose is held low, `x=wave(1, 3.0, 0.1), y=wave(3, 6.0) + wave(1, 2.0,
  0.3)` in a 6 s loop: yaw 3 degrees each way (half the medium row), nod 1 degree.

## sniff

- First mob with it. Badger: 1.4 s, `x=between(-9 + wave(2.5, 0.2), 0.0, 1.4, fade=0.4)`: the head dips
  9 degrees towards the ground with three quick nods of 2.5 degrees, `every = [6, 20]`. The snout's lowest
  point stays about 1 texel above the ground. A ground-sniffing animal dips; the vocabulary says lifts
  (`feedback/badger-sniff-down-or-up.md`).
- An action that keys the head low and does not claim it lets `sniff` play on top: over the badger's
  `dig` (body tipped 3 degrees, head -6 and a bob of 2) the dip would put the snout about 1 texel into the
  ground. Claim the head in such an action.

## dig

- Made once with a loop section: 3.0 s, way in 0.4 s (body tipped 3 degrees nose-down about the hind hips,
  hind feet planted), scraping faded in over 0.3 s, loop section [1.1, 2.3] (two scrapes of 0.6 s, one
  body rock of 1.2 s), way out 0.4 s.
- **Formulas with a constant part.** The old loop keyed the paws as `10 + wave(20, 0.6)` degrees and
  `1.0 + wave(0.3, 0.3)` texels up in the socket. Faded in with `between` after the body had tipped, the
  constant part arrived late and the front feet sank 0.52 texel at 0.4 s. Put the constant part into the
  pose (`rot(10) + pos(0, 1, 0)` on both front legs) and fade in only the waves: feet back to -0.11, as in
  the old loop.
- With `planted` hind legs the loop section did not close at the default tolerance (hind leg rotation
  0.375 degrees apart); `Timeline(..., tolerance={"rotation": 0.1, "position": 0.01})` closes it (jump
  0.05 degrees).
- Claims: the head (see `sniff`) and the front legs.

## warn

- The badger's: 3.2 s, gather 0.25 s, bristled at 0.6 s with an overshoot and lags up to 0.12 s, growl
  `between(wave(1.2, 0.11), 0.8, 2.4, fade=0.2)`, fur up as `own_scale` 7 % across and 5 % up. Loop
  section [1.0, 2.1]: ten growl periods, after the growl's fade-in and the swell's. Seam jump 0.02 degrees.
- Claims everything the display poses: body (the swell, so `breathe` rests), head, tail, ears, flank fur.

## eat_ground

- The badger's: 4 s, head down at 0.5 s, sniffs (0.5 to 1.5), bites and tugs (1.4 to 2.5), chews (2.4
  to 3.4, a nod of 1.5 degrees every 0.25 s), up at 3.85. Loop section [2.6, 3.1], two chews, well inside
  the chewing's fades (0.15 s). Seam jump 0.09 degrees. Claims the head.

## attack

- Badger: head alone, 1.2 s. Drawn back 0.7 texel by 0.2 s, thrown forward 1 texel and up 10 degrees by
  0.36 s (ease `in`), snapped down to -12 degrees at 0.46 s (the hit, `marks = { hit = 0.46 }`), two shakes
  (yaw 9, roll 5, period 0.16 s) to 0.8 s, back at rest by 1.1 s. `travel = { forward = 0.2, from = 0.2,
  to = 0.46 }`. The hidden neck filler follows the head half as far.
- A head pushed out of the chest opens a slit at the top of the neck: 1.5 texels forward gave a 0.9-texel
  gap between skull and back; 1.0 texel keeps it at 0.42.
- Moving the lunge from the body to the head took away all four leg CHECKs (legs 1.28 to 1.35 into the
  torso in the old clip).

## sleep

- Badger, made from three old clips without changing their poses: way in 0 to 3.2 s (the old
  `fall_asleep`), loop section [3.2, 9.2] (the old `sleep`: body scale `0.012 - wave(0.012, 3, 0.25)`,
  still at both ends), way out 9.2 to 16.2 s (the old `wake_up`). Formulas written to start at 0 s were
  shifted with a small helper (`later(f, start, end)` in `build.py`), so the old loop's seam carried over
  (jump 0.0004 of scale).
- Hurry stretch [11.8, 13.0], `least = 0.6`: from the end of the yawn to standing. A curled sleeper's
  getting up starts far from the loop's pose (head 115 degrees round): see
  `feedback/badger-hurry-stretch-curled-sleeper.md`.
- Claims every part the curl moves, the ears too (the sleeping ear twitch).
