# fly

A gait: flapping flight ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

From memory and footage stills: a large bird (eagle) beats slowly and
deeply and glides between beats; a parrot or pigeon beats fast and
shallow, about 4 beats a second for a macaw-sized bird, without glides.
The downstroke is quicker than the upstroke; the body rises a little on
each downstroke and the head stays level.

## Shape

A loop of whole beats, the body laid level from the perch angle:

```python
stroke = lambda t: np.sin(angle(t) + 0.25 * np.sin(angle(t)))     # +1 bottom, -1 top, fastest going down
curve(anim, "wing_right", "rotation", x=lambda t: 8 * up(t), y=90, z=lambda t: -90 - 32 * stroke(t))
curve(anim, "wing_right", "position", x=lambda t: 0.4 * np.sin(angle(t)) ** 2)   # the shoulder gives
```

- Frame 0 is exactly the pose `take_off` ends in and `land` starts from
  (the parrot's `SPREAD`, the eagle's `GLIDE`): every formula is at its
  rest value there, so no phase on the tail's or body's waves.
- Legs at the root fly with the body: give them the body's rise.
- Claims: body and both wings (`[play]`).

## What went wrong before

- **Wing through the body** (golden eagle, parrot): a folded wing with 1
  texel inside the shoulder pushes about 1.2 texels into the torso at the
  bottom of the stroke; a small outward shift of the wing (`position x`)
  at the stroke's ends keeps it near 1.

## Examples

None the owner has called good yet. Golden eagle (slow, with glides); parrot (fast, shallow).
