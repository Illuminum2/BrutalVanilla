# swim

The gait in water ([vocabulary](../../style/animations.toml)). Draft,
2026-12-09.

## What the animal does

Depends on the animal (Wikipedia, from memory for the details):

- **Phocids and the walrus**: drive with side-to-side sweeps of the hind
  flippers and the rear body; the fore flippers lie back along the flanks
  and only steer.
- **Sea lions**: drive with the fore flippers, the hind flippers steer.
- **Swimming land mammals** (bear, deer): a dog paddle with all four legs,
  the head held up.

## Shape

A loop of one sweep, 2 s for a large pinniped:

```python
curve(anim, "body", "rotation", y=wave(2, length, 0.5))
curve(anim, "head", "rotation", y=wave(2, length, 0))          # against the body's sway: the head stays on course
curve(anim, "body_rear", "rotation", y=wave(7, length, 0))
for side in ("right", "left"):
    curve(anim, f"hind_leg_{side}", "rotation", x=-80, y=wave(8, length, -0.12))   # turned back, sweeping late
    curve(anim, f"front_leg_{side}", "rotation", x=-60 + wave(4, length, 0.25), z=40 if side == "right" else -40)
    curve(anim, f"front_leg_{side}", "position", x=1 if side == "right" else -1)
```

- The swim claims the legs and the parts that carry it (body, body_rear).
- The hind flippers turned back (x -80 on the leg, -90 on the flipper)
  make the tail end of the body.

## What went wrong before

- **Fore flippers laid flat against the flanks went through the chest**
  (walrus, 2026-12): `joints` showed a new penetration of the fore legs
  into the body. Spread out 40 degrees, swung back 60, and 1 texel out
  from the side, they clear it.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `swim`).
