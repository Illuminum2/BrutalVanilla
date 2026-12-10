# walk

The gait at walking speed ([vocabulary](../../style/animations.toml)).
Draft, 2026-12-09. The general rules (the gait tool, the body in the walk,
foot figures) are in [animating](../animating.md); this note holds what
is particular to the name.

## What the animal does

Most quadrupeds walk lateral-sequence: each hind foot is followed by the
fore foot of the same side, with a duty factor of 0.6 to 0.8 (three feet
down most of the time). Pinnipeds that walk on all fours (the walrus, sea
lions) do the same, with the hind flippers turned forward under the body
and the belly close to the ground; the heavy body rolls over the planted
side (Wikipedia, walrus and sea lion articles; the rest from memory).

## Shape

```python
WALK = {"hind_left": (0.0, 0.75), "fore_left": (0.25, 0.75),
        "hind_right": (0.5, 0.75), "fore_right": (0.75, 0.75)}
result = gait.walk(mob, anim, WALK, swing=14,
                   body=gait.body_motion(roll=1.2, heave=0.3, surge=0.3, sway=0.15))
gait.follow(anim, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
```

- Short, thick legs want a small swing: 14 degrees on 9-texel fore legs
  (the walrus, 0.9 s cycle).
- The body's roll is limited by the hind legs' splay: legs under a wide
  body tip outward with the roll.

## What went wrong before

- **Roll 2 splayed the hind legs** (walrus, 2026-12): `gait.walk` warned
  of a hind leg splay of 5.7 texels. Roll 1.2 removed the warning; slide
  0.03 to 0.08, sink at most 0.10.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `walk`).
