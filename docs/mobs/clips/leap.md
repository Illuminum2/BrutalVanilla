# leap

An action: one short jump, crouch, push off, land
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: a goat or ibex gathers
(a short crouch on all four legs), pushes off with the hind legs while
the body stretches, draws the legs up at the top, reaches forward with
the front legs and lands on them first, the hind legs following. The
landing is absorbed in a second, shorter crouch.

## Shape

The poses carry the style; the path of the body is plain physics. In the
air the body's height is a parabola:

```python
T = TOUCHDOWN - TAKEOFF                     # seconds in the air
s = (t - TAKEOFF) / T                       # 0 at take-off, 1 at touchdown
y = 4 * HEIGHT * s * (1 - s)                # texels above the stance; 0 outside 0..1
```

Height and time belong together: `T = sqrt(8 * HEIGHT / g)`. Real
gravity is 157 texels per second squared (9.81 m, 16 texels to the
block). A larger `g` reads snappier, a smaller one floaty: the ibex uses
12 texels in 0.68 s, which is `g` = 208, about 1.3 times real. Pick the
height from the animal and the look, get `T` from the formula, then
adjust by eye.

Phases, with the ibex's times for a 1.7 s clip:

1. **Crouch**, 0 to 0.3 s: the body sinks, the legs bend. Ease out.
2. **Launch**, to take-off at 0.46 s: the body stretches, hind legs
   straight behind. Ease in: it speeds up into the air.
3. **Air**: legs gathered at the top (0.8 s), then the reach (1.02 s).
4. **Land**, touchdown at 1.14 s: front legs first.
5. **Crouch and up**, to 1.65 s: shorter than the first crouch.

Add the arc on top of the timeline (`t.add("body", "position", y=arc)`).
With `ground=True` the crouch bends the legs instead of sinking them and
the arc is left as it is.

This is a hop on the spot. If the game moves the mob through the air,
the clip must not lift the body as well; that is not settled yet. The
horse's `leap` is the jump under a rider, where vanilla's game lifts the
horse, so it has the poses only and no arc.

## What went wrong before

Nothing recorded yet.

- **An alarm leap is not a hop between ledges** (saiga antelope, 2026-12):
  a stiff-legged spring straight up off all four feet, the body level
  (pitch under 4 degrees), the legs swung only 4 to 12 degrees. The
  same parabola: 10 texels in 0.62 s (take-off 0.34, touchdown 0.96 s
  of a 1.4 s clip, `g` = 208 as the ibex's).

## Examples

- **ibex** (`mobs/alpine_ibex/build.py`, `leap`): the owner called it "awesome"
  (2026-12-05). A true parabola, five poses, the passive parts (beard,
  ears, tail) lagging by 0.06 to 0.08 s.
- **chamois** (`mobs/alpine_chamois/build.py`, `leap`): the ibex's poses
  and timing, 0.2 s quicker (1.5 s); the height and every position
  offset scaled by the form's leg length, so the kid (legs 7 against 9)
  leaps 9.3 texels with the same keys.
- **horse** (`mobs/horse/build.py`, `leap`): the rider's jump in 1.4 s,
  no arc: gather (the body up 8 degrees about the hind hips, the hind legs
  turned back by as much so their feet stay down) at 0.2 s, take-off at
  0.4, legs tucked (front shins -110, hocks +60) at 0.7, reach at 0.9,
  front feet down at 1.05.
