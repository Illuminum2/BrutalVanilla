# breathe

An ambient: the trunk swells and settles for as long as the mob lives
([vocabulary](../../../style/animations.toml),
[ambients](../animating.md#ambients)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: a resting animal
breathes slower the larger it is. Cattle and bison about one breath in 2
to 3 s, a deer or a dog one in 1.5 to 2 s, a marmot or squirrel about one
a second. The ribs widen more than the belly rises; asleep the breath is
slower and deeper.

## Shape

A loop of two or more whole breaths, the body's own scale:

```python
anim = mob.animation("breathe", 4.0, "loop")
own_scale(anim, "body", x=1.01 + wave(0.01, 2.0))     # 0 to 2 % wider, one breath in 2 s
```

- Width first; height at most a third of it. `own_scale` writes the
  inverse scale on the parts hanging from the body, so head, legs and
  tail keep their size and place.
- The widening should be seen but not read as a pulse: about a quarter
  of a texel on a large body, never under 0.1 texel
  ([the table](../animating.md#ambients)).
- Hair that lies on the body may rock with the breath by a degree or
  two, a tenth of a period late.
- The anchor is the body, so the clip is quiet while a gait plays and
  under an action that claims the body. An action with a far pose
  (sleep) keys its own breath in its loop section.
- **A small animal** (marmot, 2026-12): one breath a second in a loop of
  2 s, `x=1.0175 + wave(0.0175, 1.0)`, the height a third of that
  (`y=1.005 + wave(0.005, 1.0)`). On a body 6 texels wide that is 0.21
  texel, a tenth on each side. With the body counter-scaled away from
  the legs (`own_scale`) the height does not move the feet.

## What went wrong before

- **Breathing inside another clip** (every mob before 2026-12): the old
  `idle` held the breath, so it could not go on under an action or rest
  on its own. Breathing is this clip alone; `check` refuses scale in
  walk, trot and run.
- **Height** (bison, 2026-12): the bison widens only; its script notes
  that a taller swell would push the hooves into the ground. It also
  lets the legs widen with the body instead of counter-scaling them
  (`mobs/bison/build.py`, `breathe`).
- **A coat's own part held still** (marmot, 2026-12): `own_scale`
  counter-scales every part hanging from the body, a coat-only part too
  (`coat_autumn_belly`, a belly wider than the torso), which then hides
  the breathing torso. Write the loop out and leave `coat_*` parts to
  swell with the body (`mobs/alpine_marmot/build.py`, `breathe`).
- **Taken out of an old idle** (marmot): the idle's breath was 3 % in
  2 s with half as much height. The small row asks for a breath in 0.8
  to 1.2 s and height at most a third, so the breath got faster and
  flatter; that goes in the list of what changed.
- **A box with scale keys already** (domestic cat, 2026-12): the rump
  was scaled by another clip, and `own_scale` refused it. Breathe on the
  chest (`body`) alone: 3.5 % wider and a third of that taller, one breath
  a second; the rump keeps its size and nobody misses it.
- grey_seal (2.6 blocks): one breath in 3 s, every other one deeper,
  `x=1.012 + wave(0.009, 3.0) + wave(0.003, 6.0, 0.25)`,
  `y=1.003 + wave(0.003, 3.0)` in a loop of 6 s.

- **A wool layer on the body** (domestic sheep, 2026-12): `own_scale`
  on the body and again on its wool part failed ("'wool_body' already
  has scale keys"), and scaling the body alone also swells the neck, the
  legs and the tail hanging from it. The sheep scales the body (and so
  its wool) and gives each child part the inverse scale and the
  position that keeps it where it was (`(1/a - 1) * arm`), so only the
  barrel breathes.
- **A shell cannot swell** (green sea turtle, 2026-12): a turtle breathes with its limbs and throat, so `breathe` moves the head in and out 0.2 texel (`pos z`) and the front flippers 1.5 degrees, one breath in 4 s, with no scale.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`)
is the first made as an ambient: 2 % of width, one breath in 2 s, the
mane rocking 1.5 degrees with it.

The rhinoceros's (2026-12): its old `idle` breathed 1.6 % wide and half
as much high; asked on the page, the owner took the table's row. Now
2 % of width on an 18-texel barrel (0.36 texel) and 0.6 % of height, one
breath in 2.5 s, a loop of 5 s. `own_scale` keeps the feet where they
are (0.01 texel in `measure`), so a small swell in height is safe with
it.

- **A large bird** (common ostrich, 2026-12): one breath in 3 s, the
  body's scale x `1.01 + wave(0.01, 3.0)`; the legs hang from the root
  (not the body), so only the neck and the tail on the centre line get
  `1 / width` back, and the folded wings ride out on the flanks.
The otter (2026-12-09, 1.2 blocks, a 6-wide torso): `own_scale(anim, "body", x=1.0125 +
wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))`, a 3 s loop, the medium row's faster end.
The hippopotamus's (2026-12): the rhinoceros's figures on a 22-texel
barrel, one breath in 3 s.
The domestic sheep's (2026-12): 2.5 % of width and 0.8 % of height on
the woolly barrel, one breath in 3 s, a loop of 3 s, the other parts
held still by the inverse scale above.
The European herring gull's (2026-12): 2 % of width on a 4-wide torso
(0.16 texel, the floor), one breath in 1.2 s, head and tail scaled back
by the inverse; the folded wings are not counter-scaled (as the eagle's).
A fish that ram-ventilates (white shark, 2026-12) has no body swell: the head widens 0 to 2 % (`scale x=1.01 + wave(0.01, 2.0)`, 0.24 texel on a 12-wide skull) and the jaw opens up to 4 degrees with it, one beat in 2 s, as the pike's.
The common frog's (2026-12): breathing is mostly in the throat (buccal
pumping), so the jaw's own scale y goes 1 to 1.5 four times in 2 s, and
the flanks swell 0 to 6 % once in 2 s. Both with `own_scale`, so the
tongue inside the jaw and the legs keep their size.
