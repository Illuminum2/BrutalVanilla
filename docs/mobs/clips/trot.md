# trot

A gait: the middle one, two beats, for hurrying
([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10.

## What the animal does

From memory, not yet checked against references: diagonal pairs land
together, the left hind with the right fore, then the right hind with
the left fore. The back stays level; the body bobs once for each pair.
Cattle trot heavily and briefly: to hurry after the herd, or for a
few strides when hurt or startled before they break into a gallop.

## Shape

Keyed by `gait.walk` with a table of its own, the left hind foot first.
The cattle's, 0.7 s:

```python
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
gait.walk(mob, anim, TROT, swing=16, body=gait.body_motion(pitch=1.0, heave=0.3 * k))
curve(anim, "tail", "rotation", x=-8 + wave(4, 0.35, -0.2))     # held a little out, backwards only
```

- Duty 0.45: below a half, so there is a short moment with no foot down
  between the pairs.
- Same swing as the walk. The gait reads by its pairs, not by a
  bigger stride.
- Posture as a constant offset, for example tail and ears a little
  back. It fades with the gait.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The cattle's (`mobs/cattle/build.py`,
`trot`) is the figures above.
