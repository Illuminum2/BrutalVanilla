# roar

An action: neck stretched forward, jaw open, bellowing; a stag's roar,
a donkey's bray ([vocabulary](../../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-11.

## What the animal does

General knowledge, not checked against footage:

- **Red deer stag**: neck stretched forward and up, jaw open, two or
  three bellows, the neck pumping with each.
- **Donkey**: the bray, a "hee" on the in-breath and a "haw" on the
  out-breath, several in a row; head and neck forward and a little up,
  the jaw wide, the upper lip curled, the ears laid back. The head pumps
  with each breath; then it settles.

## Shape

1. **Way in**, about 0.6 s: into the pose, ears and tail late.
2. **The calls**, the loop section: the pose held, with head, neck and
   jaw pumping in one period per call, each with a later phase.
3. **Way out**, about 0.7 s: back to rest.

```python
t = Timeline(anim, planted=ALL_LEGS, tolerance={"rotation": 0.05})
t.at(0, REST).at(0.6, BRAY, ease="in_out", lag=LATE)    # BRAY = neck rot(8), head rot(38), jaw rot(-20), ears back
t.hold(until=4.9, lag={})
t.at(5.6, REST, ease="in_out", lag=LATE)
pump = lambda f: between(f, 0.7, 4.9, fade=0.2)
t.add("jaw", "rotation", x=pump(wave(10, 1.2, 0.25)))
t.add("head", "rotation", x=pump(wave(6, 1.2)))
t.add("neck", "rotation", x=pump(wave(3, 1.2, 0.1)))
```

| Mob | Call | Loop section |
|---|---|---|
| Red deer | 0.9 s | 0.9 to 3.6, three bellows |
| Donkey | 1.2 s, one hee-haw | 1.0 to 4.6, three hee-haws |

- Start the loop section after the pump's fade-in is over, not at its
  end: at 0.9 s, where the fade had just finished, the donkey's head
  kinked by 5.8 degrees a second across the seam; at 1.0 s, 3.2.
- Claim the head and the ears: the stretched head and the laid-back ears
  are the point.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The red deer's
(`mobs/red_deer/build.py`, `roar`) and the donkey's (`roar`).
