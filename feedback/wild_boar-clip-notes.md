# Clip notes from the wild boar

What the wild boar's move to the layered clips taught, one heading per
animation name, for the clip notes in `docs/mobs/clips/` (update 1, 2026-12-06).
Nobody has judged these clips on the review page yet.

## breathe

- Wild boar (1.5 blocks, medium row): one breath in 2 s, width 0 to 2.5 %
  (`1.0125 + wave(0.0125, 2.0)`, a quarter of a texel on a 10-texel chest),
  height a third (`1.004 + wave(0.004, 2.0)`), a 4 s loop. The old `idle`
  had height at half the width; cut to a third as the note says.
- A coat part that hangs from a part on the body (the winter ridge's top
  row hangs from the ridge) is held still with that part by `own_scale`.
  For a plane on the mid-line (a bristle ridge) that does not matter: the
  width does not move it and the height moves the chest's top 0.03 texel.

## sway

- Wild boar: head yaw `wave(5, 6.0) + wave(1, 1.5, 0.3)`, nod
  `wave(1.5, 3.0, 0.1)`, a 6 s loop. The old `idle` turned the head 10
  degrees, which reads as looking round: halved into the medium row.

## ear_flick

- Wild boar, upright planes on the skull: `x=twitch(0.05, 18)` tips the ear
  back (checked in a side view at 0.11 s), `z=twitch(0.05, 8 * out)` with
  out -1 on the right and +1 on the left. Over the charge (ears already 25
  back) the ear lies back along the neck at 43 degrees and touches the
  chest's front edge; it does not go through.

## tail_swish

- Wild boar, a thin 4-texel tail that flicks nearly all the time: two
  quick flicks rather than the bison's slow swish, `twitch(0.05, 25) +
  twitch(0.4, -30)` in 0.8 s (the sizes of the old idle's flicks).
  `every = [4, 12]` as the bison's.

## sniff

- The first mob with it. Wild boar: the snout lifts 6 degrees and comes
  down over 1 s (`6 * sin(pi t)^2`), with nods of 2 degrees at a 0.25 s
  period faded in between 0.2 and 0.8 s. `every = [6, 20]`. `joints`: the
  skull leaves the front legs by 0.13 texel at the top of the lift, nothing
  else.

## graze

- Rooting with shoves: a loop section from one `ROOT_DOWN` to the next
  (1.2 to 2.2 s, two shoves of 0.5 s) closes with no jump, but `measure`
  prints a kink of 68 degrees per second on the head. That is the shove
  itself (it arrives eased and leaves with `out`, fast): the same change
  of speed happens at every shove inside the section, so it is no seam
  fault.
- A constant tail wave over a rooting clip had a period (0.75 s) that did
  not divide the loop section; it went, since `tail_swish` now plays over
  a graze that leaves the tail alone.

## attack

- Wild boar, an upward toss of the tusks: the old clip pitched the body
  (-5 in the dip, +7 in the toss) with planted feet. Moved onto the head
  (-21 and +30 degrees, the toss lifting 1.6 texels and coming 2.0
  forward: 1.4 left the old form's taller chest 1.03 texels in the skull),
  the hit at 0.34 s, so it plays over the run. `joints` gave the
  same figures as before (skull in a front leg 1.36 texels at the dip,
  1.31 before).

## sleep

- Three old clips into one: the way in ends in the side pose at 2.3 s
  (lags to 2.45); the old `sleep` loop became the section 2.8 to 8.8 s by
  shifting its formulas by 2.8 s and fading its breath in and out outside
  the section (`between(wave(0.02, 3), 2.5, 9.1)`: two breaths, ends 6 s
  apart); the old `wake_up` follows from 8.8 s.
- A mob with its own lying-down helper (not `Timeline(ground=True)`) needs
  the tighter fit for the seam too: pass the tolerance through to every
  `Timeline` and `curve` it makes. Seam jump then 0.07 degree.
- The waking lifts the head 24 degrees of yaw and 18 of roll off the
  ground. With the hurry stretch after it (the getting up alone), a threat
  crossfades the head through that in 0.1 s; see
  `wild_boar-hurry-start-after-waking.md`.
- The old `wake_up` turned the head (8 degrees of yaw) while sitting up,
  inside what is now the hurry stretch; it went.

## wallow

- Wild boar: the rub as the loop section, 3.0 to 4.6 s: two rocks of 0.8 s
  and four kicks of 0.4 s, inside the window where the formulas are at full
  size (their `between` fades end at 2.95 and begin at 4.75). Hurry
  stretch 4.9 to 7.0 s (rolling back from the back onto the side, the
  belly, sitting up, standing), `least = 1.0`; the shake after it.
