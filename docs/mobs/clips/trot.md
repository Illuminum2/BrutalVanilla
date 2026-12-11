# trot

A gait: the two-beat gait between walk and run, for hurrying
([vocabulary](../../../style/animations.toml)). Draft, 2026-12, from the
mule.

## What the animal does

Hoofed animals with long legs trot on diagonal pairs (left hind with
right fore), with a short float between the beats (memory). The head
stays nearly still; it nods in the walk and the gallop, not in the trot.

## Shape

Keyed like the walk with `gait.walk` and its own table, never the
walk's with a longer stride, starting with the left hind as the walk
and the run do:

```python
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}
result = gait.walk(mob, anim, TROT, swing=22, lift=3, body=gait.body_motion(heave=0.5, roll=0.5))
```

Duty 0.42 gives the float. The mule: 0.7 s a cycle, knees folding 60
and hocks 45 degrees in the air only (zero while the foot is down, so
it cannot slide); slide at most 0.14, sink 0.04 texel. Ears, mane and
tail bounce on each beat (a wave of half the cycle, late).

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
