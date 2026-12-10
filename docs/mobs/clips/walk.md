# walk

A gait: the everyday walk, four beats, played by distance
([vocabulary](../../../style/animations.toml),
[the walk](../animating.md)). Draft, 2026-12-10.

## What the animal does

From references (cattle walking, Wikimedia Commons) and memory: a
lateral sequence walk. Left hind, left fore, right hind, right fore, a
quarter of a cycle apart, with two or three feet on the ground at every
moment. A heavy grazer rolls a little from side to side and nods its
head twice per cycle, once for each fore foot landing.

## Shape

Keyed by `gait.walk`, the left hind foot first. The cattle's:

```python
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
gait.walk(mob, anim, WALK, swing=16, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * k, surge=0.3 * k))
curve(anim, "head", "rotation", x=wave(4, 0.5, -0.1), y=wave(2, 1.0, -0.05))   # nod twice, sway once
curve(anim, "tail", "rotation", x=-4 + wave(3, 0.5, -0.25))                     # backwards only: see below
```

- Duty about 0.68, swing 16 degrees on legs 11 texels long.
- `k` is the model's leg length over the main model's. Scale heave and
  surge by it, so a form with shorter legs (a calf) bobs as much for
  its size.
- The nod runs at twice the cycle's rate, a little behind the body.

## What went wrong before

- **A tail flush with the rump** (cattle, 2026-12; the reviewer: "the
  tail clips a bit much on movement"). The tail hangs against the
  barrel's back face. A swing about z or forward about x drove it
  0.5 to 1 texel into the barrel at every step. Neither `measure` nor
  `joints` named it, because the boxes touch at rest. Now the tail
  only pitches backwards (`x` from -7 to -1).

## Examples

None the owner has called good yet. The cattle's (`mobs/cattle/build.py`,
`walk`) is the figures above.
