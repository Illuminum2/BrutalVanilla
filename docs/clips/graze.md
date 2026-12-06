# graze

An action: the head goes down to plants on the ground, pulls and chews
(the loop section), and comes up again
([vocabulary](../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: cattle and bison lower
the head slowly and chew in slow nods, about one in 0.8 s, with a tug at
the grass. A small rodent (marmot) drops the muzzle fast and nibbles in
quick small nods, four a second. Both lift the head between bouts; the
looking round then is the game's.

## Shape

Head down, a hold with the chewing on top, head up. Only the head and
what hangs from it, so the clip plays over the walk:

```python
anim = mob.animation("graze", 3.5, "once")
t = Timeline(anim, tolerance={"rotation": 0.2})
t.at(0, REST).at(0.6, NIBBLE).hold(until=3.0)                  # NIBBLE = Pose(head=rot(-26))
t.at(3.5, REST, ease="out")
t.add("head", "rotation", x=between(wave(3, 0.25), 0.7, 2.9))  # chewing, four nods a second
```

```toml
[play]
graze = { loop = [1.0, 1.75], claims = ["head"] }
```

| Mob | Way in | Head down by | Chewing | Loop section |
|---|---|---|---|---|
| Bison (large, a neck part) | 1.0 s | 55 degrees, the neck 33 | `wave(3, 0.8)` | 1.6 to 4.0, three nods |
| Marmot (small) | 0.6 s | 26 degrees | `wave(3, 0.25)` | 1.0 to 1.75, three nods |

- The loop section starts after the chewing has faded in (`between`
  fades over 0.15 s) and spans a whole number of nods; one to three is
  enough.
- Claim the head: the pose of the head is the point, and the game's
  looking and `sway` then rest while it eats.
- A long reach needs a neck filler
  ([clips and gaps](../animating.md#clips-and-gaps)); a small animal
  whose head tips 26 degrees does not (`joints`: 0.05 texel).

## What went wrong before

- **Eating inside the idle** (marmot, before 2026-12): the old `idle`
  nibbled, looked round and breathed in one loop of 8 s. Its nibbling
  is this clip with the same pose, times and chewing; the look round
  went to the game and the breath to `breathe`.
- **The seam on a fast chew** (marmot, 2026-12): with the default key
  tolerance the loop's ends differed by 0.14 degrees (limit 0.2); at
  0.15 the jump was small but the speed kinked by 10 degrees a second;
  0.2 closes it. Try a neighbouring tolerance when `measure` shows a
  seam on a fast formula.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`)
plays over its walk; the marmot's (`mobs/marmot/build.py`) is the small
animal's.
