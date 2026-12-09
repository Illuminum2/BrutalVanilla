# walk

The normal gait ([vocabulary](../../style/animations.toml),
[the walk](../animating.md#the-walk)). Draft, 2026-12-09.

## What the animal does

Most four-legged animals walk in a lateral sequence; birds walk with the
two legs half a cycle apart, both feet down at each change (general
knowledge). A bird's leg bends backwards at the ankle: the shank folds
back as the foot lifts and swings out straight before it lands.

## Shape

`gait.walk` with the animal's table and a swing; for a bird with the shank
in a part of its own (`foot_right`), fold it in the swing only:

```python
WALK_GAIT = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
gait.walk(mob, anim, WALK_GAIT, swing=20, body=gait.body_motion(roll=1.5, heave=0.2, surge=0.2, sway=0.15))
# -30 * sin(pi * u) ** 2 on foot_<side> rotation x while u, the share of the swing, runs 0..1; 0 while down
```

## What went wrong before

- **A shank fold read as a foot still down** (common ostrich, 2026-12):
  `measure` counts a foot as down while its lowest corner moves backwards;
  a fold shaped `sin(pi u)` swung the toes back faster than the leg carried
  them forward, and `measure` read slide 1.8 texels and duty 0.69. Shaped
  `sin(pi u) ** 2` (starting slowly) the slide is 0.05 at 30 degrees in the
  walk and 0.11 at 75 in the run.

## Examples

None the owner has called good yet. The heron's (`mobs/heron/build.py`)
and the common ostrich's (`mobs/common_ostrich/build.py`) are bird walks.
