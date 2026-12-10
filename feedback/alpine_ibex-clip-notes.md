# Clip notes from the ibex (2026-12-06)

What the ibex's move to the layered clips taught (`mobs/alpine_ibex/build.py`, quadruped, 1.4 blocks
long, a sturdy hoofed goat with sideways ears and a plane beard), one heading per animation
name, for the clip notes in `docs/mobs/clips/`. Nothing here was seen by the owner yet; the numbers
are `measure`'s and `joints`', on the main model and both forms (female, old).

## breathe

- A medium mob on the short end (1.4 blocks) took the red deer's numbers unchanged: one breath
  in 1.75 s over a 3.5 s loop, `own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75),
  y=1.004 + wave(0.004, 1.75))`, 0.2 texel on the 8-wide barrel. The old idle breathed in 2 s,
  2 % wide with the height at 40 % of the width (more than the third the table allows).
- The winter coat's ruff hangs from the neck, not the body, so `own_scale` needed no
  hand-written loop.

## sway

- The medium row on the head (`x=wave(1.5, 3.0, 0.1)`, `y=wave(5, 6.0) + wave(1.25, 1.5, 0.3)`,
  loop 6 s), the plane beard nodding after it (`x=wave(2, 3.0, 0.05)`, the nod's phase less
  0.05). The old idle turned the neck 4 and the head 8 + 2 degrees: 14 in all, a look round.
- The winter ruff hangs from the neck, so it stays out of the sway: keying it would have made
  the neck the anchor.

## ear_flick

- **A sideways ear** (a 3x2x1 flap standing out under the horns, its pivot at the inner
  bottom): pitch +18 tips its top 0.6 texel towards the tail, roll -10 on the right ear lowers
  its outer tip 0.5 texel (+10 on the left). Worked out by rotating the box's corners with the
  library's own rotation, not from a picture: at the default camera zoom the 2-texel flap
  shows too little. The old idle's -18 tipped it forward.

## tail_swish

- A short goat's tail (2x3x1, hanging down) flicks once: `z=twitch(0.05, 22, length=0.5)` in a
  0.6 s clip, the old idle's flick cut out.

## graze

- **The idle's chewing moved into graze** (issue: "its chewing belongs to graze"): the jaw
  grinds sideways `wave(0.4, 0.5)` and opens `-3 + wave(3, 0.5, 0.25)`, the beard swinging
  `wave(5, 0.5, -0.2)`. It replaced graze's own sideways-only chew.
- **A sweep that does not fit a short loop.** The neck sweeps `wave(5, 4.0)`; a loop of a few
  chews (0.5 s) cannot hold it. The loop section is one sweep and eight chews, `[2.8, 6.8]`,
  after the sweep's fade-in (0.4 s) and the chew's (0.15 s): jump 0.04 degree, kink 5.7
  degrees per second on the beard, with `tolerance={"rotation": 0.1, "position": 0.01}`.
  The tearing tugs (`wave(4, 0.6)`) play once before it; the second burst of the old clip went.
- Keeps body and legs in the pose (body -9 about the hind hips, all four feet planted, within
  0.01 texel of the ground over 300 frames), so its `with` is empty: the ibex stops to graze.
  Claims the head.

## sleep

- **Three clips into one**: `fall_asleep` 0 to 3.4 s, the old loop as `[3.9, 9.9]`, `wake_up`
  from 10.4 s; 17.9 s. The waking look round (`wave(16, 1.4)`, phase shifted with the clip's
  offset so its shape stays) ended 0.1 s after getting up began; getting up now starts when it
  ends, so the hurry stretch `{ from = 12.9, to = 14.7, least = 1.2 }` is the getting up alone.
- **The old sleeping breath sank the folded legs**: `wave(0.12, 3)` on the body's height dipped
  0.12 below a pose whose legs lie at 0. As `0.12 * (1 - cos)` it rises from the pose (same
  0.24 range); the loop's seam is 0.003 texel.
- **`ground=True` and a chin on the ground**: the lying chin is 0.07 texel under the ground,
  and the sleeping head's nod took it further, so `ground=True` silently lifted the whole mob
  by up to 0.14 texel, in step with the nod: the body's keys bobbed out of rhythm with the
  breath. `loose=("neck",)` (the neck and all hanging from it) leaves the old look and lifts
  nothing (`t.lifted["mob"]` 0.0). Read `t.lifted` after every `ground=True`.
- With it the feet stay within 0.01 texel of the ground (they went 1.6 texels through it at
  0.4 s and 2.0 at 1.4 s); the legs are drawn up instead, which `joints` shows as 1.07 (fore)
  and 1.77 (hind, while getting up) texels into the body.
