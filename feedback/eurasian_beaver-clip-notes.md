# Clip notes from the beaver

What the beaver (quadruped, 1.0 x 0.45 x 0.45 blocks, a low round body on 3-texel legs) taught, one heading
per animation, to go into `docs/mobs/clips/<name>.md` after the merges. Moved from an `idle` and three sleep clips,
2026-12-06; nobody has looked at it in motion on the review page yet.

## breathe

- Beaver: one breath in 2 s, `own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004,
  2.0))` in a 4 s loop: 0 to 2.5 % of an 8-texel torso, 0.2 texel. The medium row, although the animal is
  small and low; the old idle's breath was the same period at 2.4 % and half as high.
- Sleeping it keeps its own slower breath in the sleep's loop section (3 s, 3 % wide), which `own_scale`
  does not need: a plain body scale on the timeline is fine there, the legs are tucked and nothing shows.

## sway

- Beaver: `curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 2.0, 0.3))` in a
  6 s loop. The old idle's drift was 7 degrees of yaw over 8 s, which reads as looking round; 4 is enough
  on a short head. The ears hang from the head and need no keys.
- `joints`: no gap over 0.19 texel at the neck, the head stays inside the back's front.

## sniff

- First mob with it. Beaver: 1.2 s, `t.at(0, REST).at(0.2, Pose(head=rot(6))).hold(until=1.0); t.at(1.2,
  REST)` with `t.add("head", "rotation", x=between(wave(2.5, 0.4), 0.2, 1.0, fade=0.1))`: the nose lifts 6
  degrees and nods twice, 2.5 each, the old idle's nods. `every = [6, 20]`, the table's starting point.
- `joints`: the neck opens 0.3 texel at the top of the lift, under the limit.

## ear_flick

- Beaver: `x=twitch(0.05, 18), z=twitch(0.05, 8 * sign)`, small round ears (2 x 2 x 1, half sunk), back 18
  and out 8, `every = [10, 30]` (rare: the ears are small and a beaver seldom flicks them).
- The sign: the clip note's `-18` tipped the beaver's upright ear forward; pitch +18 tips its top back
  (`docs/vocabulary.md`). Check the direction with a side view before taking the example's sign
  (`feedback/eurasian_beaver-ear-flick-sign.md`).

## sleep

- Beaver: curled on the belly, 15.2 s, `loop = [3.0, 9.0]`, `hurry = { from = 11.0, to = 12.2, least = 0.6 }`.
  Way in 0 to 2.7 s (onto the belly by 1.2, curled by 2.5, the tail 0.2 s late); asleep, the breath
  `0.015 + wave(0.015, 3)` on the body's width and an ear twitch at 7.2 s; way out: uncurls by 10.2, looks
  round (head yaw `wave(10, 0.8)`) until 11.0, stands at 12.2, stretches low in front by 12.9, holds to
  13.4, stands at 14.0, shakes 14.1 to 15.0 (head, ears 0.1 s later, tail 0.2).
- The lying pose of a short-legged animal: the body down by the leg height minus 1 (`pos(0, -2, 0)`) and
  the legs drawn up into it by as much, 0.3 texel inwards; no `ground=True` needed, the feet stay within
  0.04 texel of the ground through the clip.
- Breath and head nod in the loop fade in after the last lag (2.8 s) and out after the loop's end; the
  default tolerance left the head 0.59 degree apart at the seam, `tolerance={"rotation": 0.1}` 0.009.
- An animal that uncurls and looks round before it stands cannot have a stretch that both starts near the
  loop's pose and holds no look round: the beaver's starts in the uncurled pose, 38 degrees of head yaw from
  the curled one (`feedback/eurasian_beaver-hurry-after-uncurling.md`).
- `joints` on the curled pose: the head turned 38 degrees leaves the left ear 2 texels from the torso and the
  head 1.9 from the left foreleg; the tucked legs sink 1.03 texel into the torso. Both are the pose (the
  legs are hidden on purpose), not a joint opening.

## eat_held

- Beaver: sits up 50 degrees about the hind hips, gnaws in three bursts (nods `wave(4, 0.2)`), the paws
  `wave(2, 0.4)` throughout. `loop = [2.4, 3.6]`: one burst between two pauses, three of the paws' periods.
  Put the seam in a pause of the nods, where only the continuous paw wave runs, a whole number of its
  periods apart: the seam jumps 0.012 degree.

## fell

- Beaver: stands up 65 degrees about the hind hips, gnaws in bursts (`wave(5, 0.2)`) with the head tilted
  20 degrees to one side, then the other. The old clip tilted one way once and the other way twice, so no
  two moments matched; the third burst now tilts back to the first side and the loop runs from inside the
  first burst to the same moment of the third, `loop = [2.0, 5.0]`, fifteen nods. A seam inside a burst is
  fine when the nod's period divides the loop and both ends are fully faded in.
- `joints`: the neck gap at the back is 0.57 texel at 1.0 s (the old clip's, the contributor shipped it).

## swim

- A swimmer on legs whose tail steers: `swim = { claims = ["tail"] }`, nothing else added.
