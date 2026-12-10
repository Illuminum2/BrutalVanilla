# Clip notes from the skunk (to fold into docs/mobs/clips/)

From moving the skunk (0.7 blocks long without the tail, quadruped, 3- and 4-texel legs, a trunk of
three parts `body`, `waist`, `chest` for its U bend, a tail of three sections) to layered animations,
2026-12-06. One heading per animation name.

## breathe

- Skunk (small row): `own_scale(anim, "waist", x=1.0175 + wave(0.0175, 1.0), y=1.006 + wave(0.006,
  1.0))` in a 2 s loop, the marmot's numbers: one breath a second, 0 to 3.5 % wider (0.21 texel on the
  6-wide waist), height a third. On the `waist`, not the `body`: the skunk's `body` is the rump (hips),
  the waist holds the ribs; the anchor is then `waist`, which every gait claims, so the breath rests
  in the walk as it should (`feedback/striped_skunk-breathe-on-a-split-trunk.md`).

## run

- Skunk: a clumsy gallop near a half-bound, `{"hind_left": (0.0, 0.3), "hind_right": (0.05, 0.3),
  "fore_left": (0.45, 0.3), "fore_right": (0.55, 0.3)}`, 0.4 s, swing 24, `body_motion(pitch=wave(2,
  0.4, 0.05), heave=wave(0.3, 0.4, -0.125))` (the marmot's rocking, pitch 2 instead of 2.5). Clean at
  once: slide 0.02 to 0.03 texel, sink at most 0.05, no warnings; stride 0.714 blocks (1.8 blocks a
  second), the walk's 0.281 in 1 s.
- The hind feet 0.05 of the cycle apart, not together, so the left one lands first as in the walk.
- Tail streaming: a constant lift per section (-8, -4, -12 degrees) plus a ripple at the cycle's
  rate, 3, 5 and 7 degrees, each section 0.1 of a cycle later.

## sniff

- Skunk: made from the old idle's sniffing, `x=between(-18 + wave(2, 0.25), 0.0, 1.6, fade=0.4)`
  on the head, 1.6 s, `every = [6, 20]`: the nose dips 18 degrees (the idle's) with nods of 2 every
  0.25 s. The snout stays at least 0.75 texel above the ground standing, also over `walk` with the
  ambients on. Like the badger's it dips rather than lifts: a ground-forager's sniff.

## eat_ground

- Skunk: head only, 4 s. Head down -26 degrees by 0.45 s (the snout about 0.4 texel off the
  ground); nosing (yaw `wave(6, 1.0)`, nods `wave(1.5, 0.2)`) to 1.45 s; bites `3 - wave(3, 0.45,
  0.25)` (only ever up from the ground) 1.35 to 2.25 s; chewing `2.5 + wave(1.5, 0.25)` 2.15 to 3.45 s;
  up again by 3.9 s. Loop section [2.5, 3.0], two chews; seam jump 0.012 degrees, kink 0.35 degrees per
  second. Claims the head. The ears (planes on the skull's top back corners) lift 0.55 texel off the
  chest as the head goes down: a `joints` CHECK that is no hole in the model.

## sleep

- Skunk, curled with the tail over the body, 11 s: a look at the spot (head -12) by 0.4 s; down
  onto the belly by 1.0 s (`body` `pos(0, -2, 0)`, the legs `pos(-+0.3, 2, 0)` up into the body and
  0.3 in from its sides, the hind legs also 0.3 forward, so no face lies in the body's); curled by
  2.0 s, tail lags 0.1, 0.2, 0.3. Loop section [2.6, 6.6]: two breaths, `waist` scale x
  `wave(0.03, 2.0)` (plain scale, so chest and head swell with it while lying), a tail-tip twitch at
  4.3 s; seam jump 0.0013 of scale. Wakes (7.0 to 7.5 s), gets up 7.6 to 8.6 s (the hurry stretch,
  `least = 0.5`), stretches (chest -6, front legs 30 forward lifted 0.4 in the socket, head and tail
  up) by 9.2 s, back at 9.9 s, a shake from 10.0 s (period 0.2 s, head 12, tail sections 8, 10, 12
  degrees, 0.06 to 0.14 s later), still from 10.9 s.
- The curl on a three-part trunk: `waist` yaw 25 and `chest` 30 (gentler than the spray's U, 30 and
  35), the head 45 more and pulled 0.8 texel forward out of the chest; without the pull the skull sank
  1.42 texels into the chest's side (`joints`), with it 0.
- A box tail laid over the back, not wrapped round: tail `rot(-115, -10, 0)` (up and forward over
  the rump), tail_mid `rot(-55, -10, 0)` (level forward over the waist), tail_tip `rot(-35, -10, 0)`
  (drooping onto the chest). First tries: -60/-60/-40 stood the tail up as a pillar (highest 10.5
  texels); -45/-115/-45 folded the mid section back down into the rump. Think of each section's
  summed pitch: about -120, -180 and -200 degrees from pointing straight back.
- The tail's top (with the white stripes) faces down once laid forward; the black underside shows.
- Remaining `joints` CHECKs are inside the curl: the waist turning into a tucked hind leg (1.08),
  ears and front legs moving off parts they touch at rest.

## warn

- Skunk: the stamps are `twitch(at, 24, 0.25)` on each front leg every 0.3 s, right then left. Loop
  section [0.72, 1.32], one stamp of each, both ends in the 0.05 s when neither leg moves. The first
  try, [0.75, 1.35], began on a stamp's first frame: seam jump fine (0.03 degrees) but a kink of 899
  degrees per second on the leg; at the still moment 16 degrees per second (the tail tip's quiver).
- Claims the tail sections only (the raised, fanned tail is the point). `tolerance={"rotation": 0.1,
  "position": 0.01}` to close the seam.

## spray

- Skunk: the old clip held the U for 1.5 s with a head sweep of period 1.0 s and a tail jolt of 0.15
  s; the jolt is fully in for only 0.8 s, and 1.0 does not divide with 0.15. The hold went 0.3 s longer
  (the clip 3.4 -> 3.7 s) and the head's period 1.0 -> 0.9 s (six jolts); loop section [1.4, 2.3],
  seam jump 0.026 degrees, kink 33 degrees per second on the tail's jolt (from key placement; the jolt
  itself moves 84 degrees per second).
- Claims the head as well as the tail: the head faces about 100 degrees round (waist 30, chest 35, head 35), back at the threat, and
  the game's own look at that threat would add to it.
