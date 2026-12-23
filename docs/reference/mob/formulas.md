# Formulas and key fitting

Animation from functions of time (`curve`, `wave`, `twitch`, `own_scale`),
and how every description is turned into keys the game can play.
Code: `tools/brutalvanilla/animate.py`; the shared sampler is
`tools/brutalvanilla/geometry.py`.

## Formulas

```python
own_scale(breathe, "body", x=1.015 + wave(0.015, 2), y=1.005 + wave(0.005, 2))   # breathing, period 2 s
curve(sway, "head", "rotation", x=wave(2, 2), y=wave(5, 4))
curve(ear_flick, "ear_right", "rotation", x=twitch(0.05, 25), z=twitch(0.05, -12))  # a gesture of its own
```

| Call | Does |
|---|---|
| `curve(animation, part, channel, x=, y=, z=, tolerance=None)` | Key one channel from a formula per axis: a number, `wave`, `twitch`, or any function of time in seconds; axes left out stay at rest |
| `own_scale(animation, part, x=, y=, z=)` | The part's scale from formulas, its boxes only: the parts hanging from it keep their size and place |
| `wave(amplitude, period, phase=0)` | `amplitude * sin(2 pi (t / period + phase))`; phase in periods |
| `twitch(at, amount, length=0.3)` | A flick from `at`: out to `amount`, a small rebound, still again after `length` |
| `between(f, start, end, fade=0.15)` | `f` faded in after `start` and out before `end` |

Formulas add and scale: `1.015 + wave(0.015, 2)`, `wave(2, 2) + wave(1, 0.5)`.
In a loop every period must divide the length; `curve` refuses a formula
that does not end where it starts. To keep a loop from ticking like a
clock, mix periods that all divide it and shift their phases
([ambients](../../mobs/animating.md#ambients)).

## How it is checked

Every channel is sampled densely and keyed twice, with linear keys (the
worst sample added until all are within tolerance) and with catmull-rom keys
(equal pieces between the poses, split further where needed); the one with
fewer keys is written. The keys are then played with the renderer's
sampler, which is the game's, four times as densely as they were fitted,
and tightened until they are within the tolerance: 0.5 degree, 0.05 texel,
0.002 of scale (`Timeline(..., tolerance={"rotation": 0.25})` to change).
Each fit says what was written and how close it plays:

    head rotation: 43 linear keys, plays within 0.49 deg of the intended curve
    tail rotation: 7 catmullrom keys, plays within 0.27 deg of the intended curve, seam kink 0 deg/s

**Loops.** The first and last key are equal. The game's catmull-rom
clamps its neighbours at the first and last key, which would halve the
slope at the seam and kink it; so the two segments at the seam are always
linear, and kept short until the slope across the seam differs by less
than ten times the tolerance per second (the "seam kink").

**The body carries its children.** A part's rotation, position and scale
pass to every part hanging from it: tilt the body and the legs and their
feet go with it. So turn the body about the point that must stay (`about`,
the hips for a rear) and plant the feet that must stay on the ground
(`planted`); on the test bear this kept the hind feet within 0.05 texel of
the ground through a 55-degree rear and a lunge, with no hand-made
in-between poses. To scale a part's own boxes only (breathing), use
`own_scale(animation, "body", x=1.012 + wave(0.012, 2))`: it writes the
inverse scale, and the position that keeps each pivot in place, on the
parts hanging from it (exact for parts without a rest rotation).

Timelines come out with many keys (a few dozen per channel); that is the
price of exact eases, and nobody edits them.
