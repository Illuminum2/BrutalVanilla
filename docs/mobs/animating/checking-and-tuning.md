# Checking and tuning an animation

Poses first, then the numbers, then the feel.

## Look before timing: poses

```sh
python tools/assets.py preview <id> --pose reared            # six views, preview/work/pose_reared.png
python tools/assets.py preview <id> --pose reared --view left
python tools/assets.py measure <id> --pose reared
```

`POSES` at module level in `build.py` is how the tools find poses (they are
not written into the `.bbmodel`). `measure --pose` prints the pose's
offsets, each leg's lowest point (on the ground, below it or lifted) and
boxes of different parts that sink into each other (for a flat plane,
how deep its deepest point is in the other box): those apart at rest
(through each other: fix) and those touching at rest (a turning joint
sinks; look when it is large). Show the reviewer a pose before its timing.

## Checking an animation

- `python tools/assets.py measure <id> --animation <name>` prints rotations
  and foot heights per frame. For `walk`, `trot` and `run` it adds the
  foot contacts as `gait.contacts` measures them (a foot counts as down
  while its lowest corner moves backwards under the body), at the stride
  read from the keys (or the card's table, where it still has one).
- `python tools/assets.py preview <id> --animation <name>` renders the strip.

## Fine-tuning for feel

Fine-tuning means changing the description and building again: the swing,
lift, gait table and body motion of the walk; a pose's angles; a time; an ease and its
amount; a lag; a formula's amplitude or period. Measure after each change
and answer the reviewer in those terms ("tail lag 0.1 -> 0.2 s; reared body
60 -> 55 degrees"). Do not edit generated keys and do not add `.key()`
calls to a channel a tool keyed (the tools refuse a channel that already
has keys). On a walk, keep the stance as the tool made it: the planted feet
depend on it.
