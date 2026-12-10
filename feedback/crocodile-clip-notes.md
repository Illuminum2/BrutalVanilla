# Clip notes from the crocodile

What the crocodile's move to the layered clips taught, one heading per
animation name, written as it would go into `docs/mobs/clips/<name>.md`. The
crocodile is a quadruped 3 blocks long but only 0.6 high, a reptile.

## bask

- **Shape** (crocodile, 2026-12, 15.4 s; the first `bask`): down onto the
  belly in 1.6 s (body 3 texels down, the legs splayed 75 to 78 degrees
  out to the sides, the same pose as its sleep), then the mouth opens
  slowly over 5 s (ease in_out, the old idle's cosine gape: the upper head
  up 19 degrees, the lower jaw 19 degrees down against it, so it stays on
  the ground) and is held open. The loop section, 7.0 to 12.0 s, is the
  held gape with a slow breath (`0.008 + wave(0.008, 2.5)` on the body's
  width, two breaths), the head drifting `wave(1, 5)` degrees of yaw and
  the tail parts `wave(1, 5)`, `wave(2, 5, -0.15)`, `wave(4, 5, -0.3)`.
  The way out shuts the mouth (1.2 s), then the body rises onto its legs
  (1.8 s). The hurry stretch is both, 12.2 to 15.2 s, `least = 1.0`: a
  startled crocodile shuts its mouth before it gets up, and starting the
  stretch at the held gape keeps the crossfade into it small.
- **Bask and sleep read apart** (owner's brief): both lie flat in the same
  pose; bask holds the mouth wide open and keeps a little life in head and
  tail, sleep has the jaws nearly shut (4 degrees) and nothing moving but
  the breath. Seen side by side from the three-quarter view at the same
  size, the open mouth is what tells them apart.
- **Old periods** (crocodile): the old idle drifted the tail over 10 s; in
  a loop section of 5 s that does not divide, so the tail's drift is 5 s
  now.
- Claim everything it moves (body, head, jaw, the legs, the three tail
  parts): it is a far pose and brings its own breath, so `breathe` is
  quiet under it.

## breathe

- **A reptile at the slow end** (crocodile, 2026-12): one breath in 3 s,
  0 to 2 % of the body's width, `own_scale(anim, "body", x=1.01 +
  wave(0.01, 3.0))` in a 6 s loop: the large row's slowest breath. A
  real crocodile at rest breathes slower still, from memory; nobody has
  judged on the page yet whether 3 s already reads as slow.
- Width only: on a body 5 texels high and 10 wide, 2 % is 0.2 texel each
  side.

## sleep

- **Crocodile** (2026-12, 17.2 s): way in 0 to 2.7 s (onto the belly in
  1.6 s, legs splayed, then the jaws settle nearly shut); loop section 3.2
  to 11.2 s, two breaths of 4 s, `0.012 + wave(0.012, 4.0)` on the body's
  scale x and nothing else; waking 11.6 to 15.2 s (a wide yawn, 22 degrees
  each jaw, then a look round of 6 degrees over 1 s); the hurry stretch,
  getting up alone, 15.2 to 17.0 s, `least = 1.0`.
- The old `sleep` loop moved head and jaw with the breath and flicked the
  tail tip; the owner asked for "no movement but the breath", so a
  sleeping crocodile breathes with its body only.
- **Loop sections and scale**: a body-scale breath fitted at the default
  tolerance of 0.002 left the seam 0.00204 of scale apart, just over
  `check`'s limit; `Timeline(..., tolerance={"scale": 0.001, ...})` closes
  it.

## hiss

- **Loop section** (crocodile, 2026-12): the held threat, 1.0 to 2.6 s, one
  swing of the head (`wave(3, 1.6)` of yaw), two flicks of the tail tip
  (`wave(9, 0.8)`) and eight trembles of the jaw. The old jaw tremble of
  0.25 s does not divide 1.6 s; 0.2 s does, and looks the same. The hold
  was 1.7 s, too short for a whole head swing after the fades, so it is
  2.3 s now (clip 3.0 -> 3.6 s).
- Claims head and jaw: the open mouth facing the threat is the point.

## eat_ground

- **Loop section from one bite to the next** (crocodile, 2026-12): 0.5 to
  2.2 s, a bite, the toss and the swallowing snaps; the second toss leads
  back to rest. Both ends are the same pose reached with an ease in_out,
  so there is no jump; the kink `measure` prints (52 degrees per second
  on the head) is the fast start of the toss (ease `out`) that the clip
  always had right after a bite.

## death_roll

- **Whole turns end at rest** (crocodile): two turns of the body to 720
  degrees need no turn back; `check` and the loop-seam test treat a
  rotation that differs by whole turns as the same pose.
- No loop section: the roll accelerates and slows through the whole clip,
  so no stretch of it repeats with the same speed at both ends. A held
  roll would need a steady middle at one constant speed.

## swim

- **The tail drives it** (crocodile): `swim = { claims = ["tail",
  "tail_mid", "tail_tip"] }`, as the table in *What a gait claims* says for
  a swimmer on legs.
