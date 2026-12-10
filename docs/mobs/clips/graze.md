# graze

An action: the head goes down to plants on the ground, pulls and chews
(the loop section), and comes up again
([vocabulary](../../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: cattle, bison and
rhinoceros lower the head slowly and stay down; they tear and chew in
slow nods, about one in 0.8 s, sweep the head slowly from side to side
over the grass, and take a step now and then without lifting it. A small
rodent (marmot) drops the muzzle fast and nibbles in quick small nods,
four a second. All lift the head between bouts; the looking round then
is the game's.

## Shape

1. **Way in**, 0.6 to 1.2 s: the head down, ease `in_out` on a large
   animal, ears and hair late.
2. **Chewing**, the loop section: nods of 1.5 to 3 degrees on top of the
   held pose; a sweep to each side on top where the animal does it. All
   the chewing is here, none on the way in or out.
3. **Way out**, 0.5 to 1.1 s.

Only the head and what hangs from it, so the clip plays over the walk
(`with` in the play data lists the gaits) and the step now and then is
the game's, not a key on a leg:

```python
anim = mob.animation("graze", 3.4, "once")
t = Timeline(anim, tolerance={"rotation": 0.15})
t.at(0, REST).at(0.6, NIBBLE).hold(until=2.9)                  # NIBBLE = Pose(head=rot(-26))
t.at(3.4, REST, ease="out")
t.add("head", "rotation", x=between(wave(3, 0.25), 0.6, 2.9))  # chewing, four nods a second
```

```toml
[play]
graze = { loop = [0.75, 2.75], claims = ["head"] }    # eight nods: way in 0.75 s, hold 2 s, way out 0.65 s
```

| Mob | Way in | Head down by | Chewing | Loop section |
|---|---|---|---|---|
| Bison (large, a neck part) | 1.0 s | 55 degrees, the neck 33 | `wave(3, 0.8)` | 1.35 to 3.75, three nods |
| Rhinoceros (large) | 1.2 s | 27 degrees | `1.5 + wave(1.5, 0.8)`, a sweep `wave(7, 3.2)` | 1.6 to 4.8, one sweep, four nods |
| Marmot (small) | 0.6 s | 26 degrees | `wave(3, 0.25)` | 0.75 to 2.75, eight nods |
| Domestic sheep (wool layer, a neck part) | 0.8 s | the neck 55, the head 32 more | `wave(3, 0.5)` | 0.95 to 2.95, four nods |

- The loop section starts after the chewing has faded in (`between`
  fades over 0.15 s) and spans a whole number of nods, at least one
  round of everything that repeats (the nods and a sweep) and at least
  1 s. The chewing ends with the hold: the way out only lifts the
  head.
- **Every period in the loop section must divide its length.** The
  rhinoceros swept in 3.8 s and nodded in 0.8 s, which never line up;
  the sweep became 3.2 s, four nods, and the loop is one sweep.
- Claim the head: the pose of the head is the point, and the game's
  looking and `sway` then rest while it eats. Do not claim the ears,
  which may flick.
- A long reach needs a neck filler
  ([clips and gaps](../animating.md#clips-and-gaps)); a small animal
  whose head tips 26 degrees does not (`joints`: 0.05 texel).

## What went wrong before

- **Eating inside the idle** (marmot, before 2026-12): the old `idle`
  nibbled, looked round and breathed in one loop of 8 s. Its nibbling
  is this clip with the same pose, times and chewing; the look round
  went to the game and the breath to `breathe`.
- **The seam on a fast chew** (marmot, 2026-12): with the default key
  tolerance the loop's ends differed by 0.14 degrees (limit 0.2). Which
  tolerance closes it depends on where the loop lies: 0.2 closed the
  first, 0.75 s section, 0.15 closes the 2 s one from 0.75 s (a jump of
  0.012 degrees). Try a neighbouring tolerance when `measure` shows a
  seam on a fast formula.
- **Periods that do not fit the loop** (rhinoceros, 2026-12): see the
  rule above; the sweep's period had to change to close the section.
- **A sliver of a hold** (marmot, 2026-12): three nods, 0.75 s, after
  the old advice to keep the loop short, with more than a second of
  chewing left in the way out. Now eight nods, 0.75 to 2.75 s. The hold carries all the
  chewing; nothing in the game needs it short.

- **A wool layer opens at the bend** (domestic sheep, 2026-12): the
  reviewer saw the neck part from the body three times running ("the
  neck shouldn't separate", "still a big cut", "still a white spot").
  What closed it: a hidden filler of fleece, `wool_scruff`, a part of
  the body that turns by about three quarters of the neck's angle
  (-42 for -55, with a 1 texel drop and slide) and 0.05 s later, plus a
  woolly neck one texel deeper into the chest. Texels hidden at rest
  must be painted as the fleece around them, not darkened as a joint:
  they are exactly what shows when the neck lifts away.
- **A filler flush with another cube takes its colours** (domestic
  sheep, 2026-12): the filler's top lay in one plane with the bare
  neck's top, so `match_flush` copied the neck's skin onto it, and a
  brown strip showed in the wool when the neck went down ("make those
  white"). Keep a filler's faces out of every other cube's planes
  (filler 1 texel lower), and look at it in the pose, not at rest.
- **The muzzle short of the ground** (domestic sheep, 2026-12): turning
  the neck alone left the mouth a texel above the grass; the neck moves
  down and forward with its turn (`rot(-55) + pos(0, -2, -1.5)`), as a
  real neck slides out of the chest.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`,
with a neck filler) plays over its walk; the rhinoceros's
(`mobs/white_rhinoceros/build.py`) adds the sweep; the marmot's
(`mobs/alpine_marmot/build.py`) is the small animal's.

The domestic sheep's (`mobs/domestic_sheep/build.py`, 2026-12) is the
row above, with the wool filler: graze on a mob with a wool layer.
