# charge

A gait: the head-low rush at a threat, where it looks different from the
run ([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10, from one mob (woolly mammoth).

## What the animal does

From memory: an elephant's real charge (not the mock charge, which is
`warn`) has the ears pinned back, the trunk curled under out of the way
and the head low, the tusks forward. The legs move as in the animal's run.

## Shape

The run's footfall table and swing, keyed again under the name, with the
head, trunk and tail held in the charge's pose by formulas:

```python
anim = mob.animation("charge", RUN, "loop")
gait.walk(mob, anim, AMBLE, swing=22, body=gait.body_motion(heave=0.3, pitch=1.0))
curve(anim, "head", "rotation", x=-14 + wave(2, RUN / 2, -0.1))
```

- The same period and footfalls as `run`, beginning with the same foot,
  so the game fades between them while the mob moves.
- Trunk segments curled back (-10, -45, -50, -20 from root to tip) with a
  small swing; tail up at -40.
- The threat before it is `warn`, the hit `attack`: three clips.

## Learned

- Woolly mammoth (2026-12): a straight copy of the run's legs measures the
  same foot figures (slide 0.14, sink 0.12 texel); only the held parts differ.
