# Clip notes from the moose (2026-12-06)

What the moose's move to the layered clips taught, one heading per animation name, for the
clip notes in `docs/mobs/clips/`. Nothing here was seen by the owner yet.

## breathe

- **A coat's part on the body** (moose, winter coat): `coat_winter_fringe_right/left` are
  planes on the chest's sides, children of the body. `own_scale` holds them still, so the
  chest (10 wide) would swell 0.1 texel through each of them. The moose's `breathe` writes
  `own_scale`'s inverse scale and position out by hand and leaves the `coat_` parts out, so
  they scale with the body (as the marmot's).
- Moose figures: one breath in 2.5 s over a 5 s loop, width `1.01 + wave(0.01, 2.5)`, height
  `1.003 + wave(0.003, 2.5)`, the large row and the rhinoceros's numbers.

## sway

- Moose: the large row exactly, on the head only: `x=wave(1.5, 4.0, 0.1)`,
  `y=wave(6, 8.0) + wave(1.5, 2.0, 0.3)`. The old idle turned the neck 3 and the head 7
  degrees and swung the dewlap; the dewlap hangs from the neck, not the head, so keying it
  would have made the neck the anchor. Left out.

## ear_flick

- **Upright ears flick back with +x** (moose): its ears are 3x5x1 upright plates on a head
  tipped 18 degrees nose-down. `x=twitch(0.05, 18)` tips the top back (a side preview at
  0.12 s shows the ear come upright from its forward lean); the guide's -18 would tip it
  forward, as on the beaver. Out is `z=twitch(0.05, -10)` on the right ear, +10 on the left.

## tail_swish

- Moose: the old idle's tail flick (22 degrees) became this gesture,
  `z=twitch(0.05, 22, length=0.6) + twitch(0.75, -14, length=0.5)` over 1.4 s, slightly
  less than the bison's for the short tail; `every = [4, 12]`.

## graze

- **Two periods that do not divide** (moose): pulls of the head every 0.9 s and chewing
  every 0.7 s left no loop section. The chewing went to 0.9 s, one chew a pull.
- **Put the seam where both sides are still**: the loop section `[2.9, 4.7]` runs from the
  top of one pull to the top of the next but one. The pull arrives with `ease="out"` and
  leaves with `ease="in"`, so the speed is zero on both sides of the seam (kink 5.5 deg/s on
  the muzzle's chewing, jump none).
- A kneeling graze claims the front legs and shins as well as the head: they prop the body.
- **A form's longer dewlap** (moose, old bull, 8 texels against 6): it went 0.5 texel into the
  ground in the kneeling graze. The script folds the dewlap 10 degrees further back per texel
  it is longer than the bull's (`bell_low` in `mobs/moose/build.py`), from the part's own box.

## browse

- Moose: neck down 45 degrees, head 10, the head pulling `wave(2.5, 1.4)` and the muzzle
  chewing `wave(1.5, 0.7)`: the loop section `[1.4, 2.8]` is one pull and two chews, after the
  dewlap's lag (1.12 s) and the formulas' fade-in (1.35 s). Keys neck, head, muzzle and
  dewlap only, so it plays over walk, trot and run; it claims the head.
- `joints` shows the neck 2.3 texels into the chest at the low point, as in the old
  `graze_high`; no gap.

## warn

- **A stamp's loop section from the hoof's top to its top** (moose): `[0.95, 1.5]`, the
  hoof arriving up with `ease="out"` and leaving down with `ease="in"`, so no hold was
  needed. `measure` still prints a kink of 27 deg/s on the leg there, from its frame step.

## attack

- Moose: the hoof strike keys body and legs (it rises on the hind legs), so it has an empty
  `with` and no `travel`; `marks = { hit = 0.55 }`, the end of the downward strike.

## run

- **Mirrored to begin with the left hind foot** (moose): its gallop began with the right
  hind foot, the walk and trot with the left. Mirroring the table (`hind_left` 0.0,
  `hind_right` 0.1, `fore_left` 0.4, `fore_right` 0.5) kept the slide at 0.18 to 0.19 texel.

## sleep

- **Three clips into one** (moose): `fall_asleep` 0 to 4.0 s, the old `sleep` loop as the
  loop section `[4.0, 10.0]`, `wake_up` from 10.0 s; 18.7 s in all.
- **The sleeping breath as 1 - cos**, as the rhinoceros: `0.12 * (1 - cos(2 pi (s - 4.0) / 3))`
  on the body's height, 0 at both ends of the loop section with zero speed, so no fade and a
  seam of 0.0014 texel. The old loop's `wave(0.12, 3)` went below the lying pose; this one
  rises from it.
- **Getting up was no slower than lying down** (2.2 s against 2.3 s): stretched to 2.9 s,
  the hurry stretch `{ from = 12.4, to = 15.4, least = 1.2 }`.
- **`ground=True` on folding one-box legs with a knee**: the front shins went 7.7 texels
  through the ground in the old clips; with it, none, but the front legs are drawn 7.8 texels
  up into the chest for a moment (`t.lifted`). The mob itself was not lifted (0.0).
- The old bull's longer dewlap went 1.2 texels into the ground lying with the head up; folded
  20 degrees further from its own length (see graze).
