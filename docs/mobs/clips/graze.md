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
| Donkey (medium, a neck part) | 1.2 s | neck 100, head back up 45 (foal: 90, 40) | a pull every second, jaw `-3 + wave(3, 0.5)` | 1.5 to 3.5, two pulls |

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

- **Under water** (platypus, 2026-12-11): the bill swept side to side over the bottom (head yaw `wave(16, 0.6)`), the body nose-down 15 degrees, the front paddles holding it in place (`wave(12, 1.2)`), loop 0.9 to 3.3 s: four sweeps.

## What went wrong before

- **A neck too short for the legs** (reindeer, 2026-12): a 9-texel neck
  on 13-texel forelegs left the muzzle 5 texels above the ground with
  the neck turned straight down. Sinking the neck into the chest as it
  tips (`rot(-80) + pos(0, -4, -1)`, its base staying inside the chest)
  brought the muzzle to the ground with the legs straight, as a deer
  grazes; check the lowest point with `measure <id> --pose graze`.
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
- **A sweep that swings the neck into the forelegs** (woolly rhinoceros,
  2026-12): a head carried low, swept ±14 degrees of yaw with 4 of roll
  about the neck pivot, pushed the neck and the throat fur 1.9 texels
  into the upper arms at each turn (`joints`). The head reaching 2
  texels forward as it goes down, the sweep ±9 and ±2, and the throat
  fur 2 texels shorter and narrower closed it. A low-headed grazer that
  sweeps (snow, a rhino clearing the ground) needs the reach forward.
- **The loop starting before the ears arrive** (woolly rhinoceros): the
  sweep began at the end of the way in, while the ears' lag of 0.18 s
  was still on its way. Start the loop section (and what repeats in it)
  after the last lag has arrived.
- **A gap behind the lowered head** (cattle, 2026-12). With the neck
  tipped 45 degrees, a head rotated about its own pivot left gaps of
  1.1 to 1.3 texels at the neck and 1.5 at the dewlap. The fix was to
  move the head's pivot where the tipped neck carries it (`on_neck` in
  `mobs/cattle/build.py`: rotate the head's pivot about the neck's,
  then add the difference as the head's position) and to lengthen the
  dewlap into the brisket. The overlaps left are inside the skull and
  the barrel.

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

- **A tug that reads as one** (saiga antelope, 2026-12): a plain wave
  on the head reads as nodding, not tearing. One sharp tug per round is
  `-3 * max(0, sin(2 pi (t - start) / round)) ** 8`, with the chewing
  (`jaw` and `nose`, period 0.5 s) on top; two rounds of 2 s in a 4 s
  hold. A medium antelope reaches the grass with the neck at -66, the
  head -18 and the body -6 about the hind hips, feet planted.
- **Hanging coat planes swing into the chest** (saiga's winter mane):
  with the neck down 66 degrees, planes under the neck went 1 texel into
  the chest and the forelegs. Turn them forward with the neck (50
  degrees) in the grazing pose; `measure --model <id>.bbmodel:<coat>
  --pose grazing` shows them.
- **A turtle's bite** (green sea turtle, 2026-12): head down 14 degrees, then bites of 3 degrees with a 0.4-texel tear back, one in 0.6 s, `loop = [0.6, 3.0]`.

- **A short neck pushing into the chest** (capybara, 2026-12): the head
  pitched 38 degrees about the top of a short neck drove the skull's lower
  back corner 1.5 texels into the chest. Moving the head 0.8 texel forward
  and 0.3 down in that pose (`rot(-40) + pos(0, -0.3, -0.8)`) brought it
  under 1 with no gap and the nose in the grass.

- **A short neck over the forelegs cannot reach the ground** (donkey,
  2026-12): neck 13 long, its base right above the forelegs. Neck turned
  down far enough for the muzzle to touch, the head swung back into the
  forelegs by a texel or two. Scan neck and head angles in numbers (the
  lowest muzzle point and the depth into the legs below the chest) and
  take the lowest muzzle that stays clear. Lifting the head back up
  against the neck is what keeps the muzzle in front of the legs.
- **The neck must leave the chest through its front face** (donkey,
  2026-12, note 16): at neck -115 the muzzle came to 1.8 texels above the
  ground, but the neck's underside came out below the chest's lower front
  edge, which shows as the neck clipping through the chest's bottom. In
  the same scan, also print the lowest neck point just in front of the
  chest and keep it above the chest's bottom: -100 on the adult (neck
  leaves at y 13.2, chest bottom 12; muzzle 3.5 up), -90 on the foal,
  whose chest is only 6 deep. A muzzle a few texels above the grass reads
  fine.
- **A small grazer that hops while it eats** (European rabbit,
  2026-12-11): head only, -38 degrees with `pos(0, -0.5, -0.3)` to reach
  the grass from a short neck, nibbles `wave(3, 0.25)`, loop 0.6 to 2.6 s;
  the ears follow 0.08 s late. It plays over the slow hop.

- **A push that starts fast at the loop's start kinks the seam** (domestic pig, 2026-12): the shoves keyed with `ease="out"` right after the held pose gave a head speed jump of 66 degrees per second across the seam (`measure --animation graze`); `in_out` on the shove brought it to 15.

- **A long neck folding into the chest** (dromedary, 2026-12): the lower
  neck turned down 50 to 60 degrees went 1.1 to 1.6 texels into the chest,
  and so did the upper neck below it. A texel down and a texel forward
  with the turn (`rot(-55) + pos(0, -1, -1)`, upper neck -58, head +62)
  cleared both and left the nose 2 texels over the ground.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`,
with a neck filler) plays over its walk; the rhinoceros's
(`mobs/white_rhinoceros/build.py`) adds the sweep; the marmot's
(`mobs/alpine_marmot/build.py`) is the small animal's.

The common ostrich's (2026-12), a long-necked bird: the beak cannot reach
the ground with the neck alone (reach 14 texels from a base 22 up), so the
body tips 35 degrees about the hips and the neck bends 105; the pecks are
`wave(-5, 0.45)` on the upper neck in two bouts with a look up between,
all in the loop section 1.1 to 5.9 s. The loop must start after the
lagged head has arrived (`check` refused 0.84 degrees at 0.9 s).
The chamois's (`mobs/alpine_chamois/build.py`) has an upright neck at
rest: the neck turns -115 degrees and comes 2 texels forward (clear of
the forelegs, which it hit at -80 with no offset), the head +35; the
muzzle ends 0.14 texel into the ground. For a seamless loop section the
tug period divides it (0.6 s into 3.6 s) and the neck sweep is full over
all of it (`between` from 0.4 s before to 0.4 s after).
The hippopotamus's (2026-12): the head down 28 degrees puts the jaw's
front on the ground (`measure --pose`: lowest point 0); the lower jaw,
a part of its own, crops in time with the nods, `-4 + wave(4, 0.8)`.
Went wrong: a loop section 0.1 s from the end of the formulas' `between`
window, and the default key fit, left the seam 0.34 degrees open; keep
0.3 s between the loop's ends and the window's, and fit the timeline at
0.1 degree.
The domestic sheep's (`mobs/domestic_sheep/build.py`, 2026-12) is the
row above, with the wool filler: graze on a mob with a wool layer.
