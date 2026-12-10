# Clip notes from the lynx

What the lynx (quadruped, 1.3 blocks long, 8x7x12 body, 3x7x3 column legs) taught, one heading per
animation, for the clip notes in `docs/mobs/clips/`. None of it is approved by the owner yet.

## breathe

- Medium row, first made: `own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 +
  wave(0.004, 1.75))`, loop 3.5 s (two breaths). On the 8-wide body 2.5 % is 0.2 texel. A cat's
  coat part (the snow coat's ruff) hangs from the head, not the body, so `own_scale` needed no
  hand-written loop.
- The old idle breathed once in 3 s; the Ambients row (1.5 to 2 s) was taken instead, as the brief
  asked. Whether 1.75 s reads as panting on a resting cat is for the page to judge.

## sway

- Medium row: `x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3), z=wave(1.5, 6.0, 0.05)` on
  the head, loop 6 s. The old idle turned the head 14 + 3 degrees and tilted it 4 into the look:
  that was looking around, which the game does now; the sway keeps a tilt of 1.5.

## ear_flick

- Upright ears (2x3x1, pivot at the bottom back): back is positive pitch, `x=twitch(0.05, 16)`,
  and out is negative roll on the right ear, `z=twitch(0.05, -10)`; the bison's horizontal ears
  used the opposite pitch. Check the sign against the part's shape, not another mob's numbers.

## tail_swish

- A stub tail (2x2x4, resting 30 degrees down) flicks its tip instead of swishing: one
  `twitch(0.05, 12)` of yaw in a 0.4 s clip, `every = [4, 12]`.

## run

- A bounding gallop for a cat: `{"hind_left": (0.0, 0.3), "hind_right": (0.06, 0.3), "fore_left":
  (0.45, 0.3), "fore_right": (0.57, 0.3)}`, swing 24, `heave=0.25` only, 0.45 s: stride 1.24
  blocks, slide at most 0.08 texel, sink 0.10, no warnings. `heave=0.3` sank the left hind foot
  0.16. The posture is constant offsets: head -6, ears +18 (back), tail -30 (up), rocking at twice
  the cycle's rate.

## stalk

- Played by time: stride 0.334 blocks per 1.6 s, so its feet match the ground at 0.21 blocks per
  second only; that speed goes into `behaviour.md`.

## pounce

- Made as a hop on the spot like the ibex's `leap`: crouch 0 to 0.4 s, the hind-end wiggle (body
  yaw `wave(3, 0.25)`, tail yaw `wave(8, 0.25, -0.1)`) as the loop section 0.6 to 1.1 s, take-off
  1.40 s, a parabola 6 texels high to touchdown at 1.88 s (g = 208, as the ibex), land on the
  forepaws with the body pitched 8 degrees about the front hips, settle to rest at 2.4 s.
- A planted timeline cannot hop: the planted legs are solved to stay on the ground while the body
  flies. Without `planted`, a crouch on rigid legs is the legs drawn up into the body
  (`pos(0, 1.7, 0)`) and angled by the body's shift back (`rot(6.5)` for 0.8 texel at a 7-texel
  leg), checked with `measure --pose crouch` (feet at 0.02).
- The wiggle's seam shows a "kink" of 50 degrees per second in `measure`: that is the sine's
  curvature over the 0.01 s step, not a kink (feedback/eurasian_lynx-seam-kink-counts-curvature.md).

## attack

- A bite of the head alone, 0.9 s, so it plays over every gait (`with` is walk, run, stalk): draw
  back `rot(8) + pos(0, 0.3, 0.6)` by 0.12 s, ease out; snap to `rot(-14) + pos(0, -0.4, -0.8)`
  by 0.3 s, ease in (`marks.hit = 0.3`); hold to 0.42; back by 0.85. Ears flat (+14 to +16) and
  claimed. The head moved forward 0.8 out of its 1-texel inset leaves no gap in `joints`.

## eat_ground

- Crouched over the kill, 4 s: body 1.5 down and 5 degrees nose down about the hind hips, all four
  feet planted (they are solved, the legs drawn 1.5 into the body), head `rot(-42) + pos(0, -1.2,
  -0.6)`. The loop section 1.0 to 3.0 s: tearing tugs `wave(6, 0.5, -0.25) + 6` on pitch with
  `wave(5, 0.5)` of yaw, and the head tilted `wave(8, 1.0)` of roll to shear with the side teeth;
  claims the head.
- A beard plane hanging under the back of the jaw (the lynx's ruff) swings back into the chest
  and between the forelegs when the head goes down: 1.5 texels into the legs in `joints`. A plane
  cannot be folded unless it is a part of its own.

## sleep

- A cat lying sphinx-like with the chin on the forepaws, on one-box legs: body `pos(0, -6, 0)`,
  forelegs `rot(90) + pos(-0.5, 1, 0)` (straight forward, half a texel inward so they lie close
  together and no faces are flush with the body's sides), hind legs `rot(90) + pos(0.5, 1, 0)`
  (folded forward along the flanks, half a texel out), head `rot(-4) + pos(0, -0.2, 0)`, the stub
  tail `rot(20, 30, 0)`. Every foot at 0 in `measure --pose`.
- The way in through a sit: body `rot(33, about=FRONT_HIPS)`, forelegs `rot(-33)` to stay upright,
  hind legs `rot(57) + pos(0, 0.85, 1.5)` (flat on the ground and slid back along the body so the
  hind feet do not cross the forelegs: without the slide they overlapped by 1.21 texels).
- The way out: wake and look round (yaw `wave(14, 1.2)`), get up front first through the same
  sit (the hurry stretch, 10.4 to 12.7 s, 1.4 times the way in), then the cat's stretch: body
  `rot(-14, about=HIND_HIPS)`, forelegs `rot(78)` reaching forward, hind legs `rot(14)`.
- Loop section 3.4 to 8.2 s: two breaths of 2.4 s (`wave(0.02, 2.4)` on the body's width), an ear
  twitch at 4.6 s and a tail flick at 6.3 s. Seam jump 0.02 degree.
- The chin on the paws puts the beard plane 1.5 texels into the forelegs; it shows only between
  the paws.
