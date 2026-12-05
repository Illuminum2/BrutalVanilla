# breathe

An ambient: the trunk swells and settles for as long as the mob lives
([vocabulary](../../style/animations.toml),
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

## What went wrong before

- **Breathing inside another clip** (every mob before 2026-12): the old
  `idle` held the breath, so it could not go on under an action or rest
  on its own. Breathing is this clip alone; `check` refuses scale in
  walk, trot and run.
- **Height** (bison, 2026-12): the bison widens only; its script notes
  that a taller swell would push the hooves into the ground. It also
  lets the legs widen with the body instead of counter-scaling them
  (`mobs/bison/build.py`, `breathe`).

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`)
is the first made as an ambient: 2 % of width, one breath in 2 s, the
mane rocking 1.5 degrees with it.

The rhinoceros's, moved over from its old `idle` (2026-12): 1.6 % of
width on an 18-texel barrel (0.29 texel), one breath in 2.5 s, a loop of
5 s. Its old swell was half as tall as wide; cut to a third (0.5 %), as
[ambients](../animating.md#ambients) asks. `own_scale` kept the feet
where they were (sink 0 in `measure`), so a small swell in height is
safe with it.
