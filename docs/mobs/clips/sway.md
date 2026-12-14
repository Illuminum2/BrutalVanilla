# sway

An ambient: the small slow motion of an animal holding still
([vocabulary](../../../style/animations.toml),
[ambients](../animating.md#ambients)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: a large grazing animal
at ease lets its head drift, a slow turn to one side and back with a
small nod, the beard or dewlap swinging after it. Small animals do not:
they hold still and move in jerks. A bird holds its head fixed. A fish
holding its place sculls with its side fins.

## Shape

A long loop, rotation only, on the head and what hangs from it:

```python
anim = mob.animation("sway", 8.0, "loop")
curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))
curve(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))
```

- Yaw up to about 6 degrees each way, once per loop, with a second,
  smaller wave of a quarter of the period on top; the nod 1 to 2 degrees
  at half the period. The periods all divide the loop and their phases
  differ, so the head never repeats a simple figure.
- Hair follows by a small negative phase.
- Never the body or a leg. On a mob with a head of its own the anchor
  is the head: the clip is quiet under an action that claims the head.
  A fish's hangs from a fin, and rests while it swims.
- The game turns the head to look on top of this
  ([what the game moves itself](../animating.md#what-the-game-moves-itself)),
  so the sway must stay small enough to add to a look without reading
  as a second one.

## What went wrong before

- **One clip for all of standing** (every mob before 2026-12): the old
  `idle` held the sway, the breath and the flicks in one loop. By its
  design the flicks came at the same moment of every loop, and nothing
  could be quieted on its own under an action. The sway is this clip,
  the flicks are gestures.
- grey_seal: a seal's head hangs from a `neck` part, so the anchor is
  the neck: `neck` x `wave(1.2, 4.0, 0.1)`, `head` y
  `wave(5, 8.0) + wave(1.5, 2.0, 0.3)`. Keep the hind flippers out of
  it: a second branch would muddle the anchor.
- **A low reptile** (green sea turtle, 2026-12): head only, yaw 4 degrees over 8 s plus 1 over 2 s, nod 1.5 over 4 s with a 1-degree lowering.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`)
is the first: the figures above.

The rhinoceros's (2026-12) is the figures above. Its old `idle` drifted
4 degrees over 10 s with a nod of 1.5 over 5 s; asked on the page which
to keep, the owner took the table's row.

The otter (2026-12-09): the medium row, `x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 2.0,
0.3)` in 6 s.
The hippopotamus's (2026-12): the rhinoceros's, slower (9 s loop), the
drift 5 degrees.
The domestic sheep's (2026-12): the head nods 1.5 degrees over 3 s and
drifts 4 degrees side to side over 6 s with a 1.2 degree wobble of
1.5 s on top, a loop of 6 s.
The griffon vulture's (2026-12) is the first bird's: a bird holds its
head still, but a vulture's long neck drifts. It keys the `neck` (the
anchor), yaw 3 degrees over 8 s with a 1-degree wave over 2 s, a nod of
1.5 over 4 s, and the head a little late, half as much.
