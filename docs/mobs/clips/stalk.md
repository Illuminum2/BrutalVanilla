# stalk

A gait played by time: low and slow towards prey
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the lynx and the lion.

## What the animal does

From memory: a cat creeping up on prey keeps its legs bent, the body and
head low, the head below the shoulders; it places each foot and pauses.

## Shape

The walk's footfall table with a small swing and a constant lowered,
nose-down body, given to the gait tool (never as keys on the body
afterwards):

```python
gait.walk(mob, anim, LION_WALK, swing=12,
          body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
curve(anim, "head", "position", y=-1.5)
curve(anim, "head", "rotation", x=-3 + wave(-0.4, 1.0, -0.05))
```

- The lion: 2.0 s a cycle, swing 12, ears forward 10, the tail low with
  its tip twitching (`wave(10, 0.5)`).

## What went wrong before

- **The head pushed forward opened a gap** (lion): `head position z -1`
  pulled the skull 0.82 texel off the chest's front. Lower the head only.

## Examples

The lynx's (`mobs/eurasian_lynx/build.py`) and the lion's; none the owner has
called good yet.
