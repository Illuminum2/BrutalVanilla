# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10.

## What the animal does

- A fish (pike) bends side to side: a wave in yaw from the middle of the
  body to the tail fin.
- A whale or dolphin (orca) bends up and down: the flat fluke beats in
  pitch, the head and front body almost still. From memory and the
  orca's references; a cruising orca beats about once per 1 to 1.5 s.

## Shape

One loop of one beat. The wave grows towards the tail and arrives later
the further back the part is:

```python
WAVE = {"body": (1.5, 0.0), "tail": (9, 0.15), "tail_fin": (16, 0.30)}   # amplitude, phase lag
for part, (amount, lag) in WAVE.items():
    curve(anim, part, "rotation", x=wave(amount, BEAT, -lag))            # x for a whale, y for a fish
```

The paired fins are held a little out and barely move; the head bobs a
hair against the tail (the orca's 0.8 degrees, half a beat off).

```toml
[play]
swim = { claims = ["tail_fin", "fin_right", "fin_left"] }
```

## What went wrong before

- Orca: a strike that keys the tail fin moves a part `swim` claims, so
  `check` refuses its `travel`. Let the fluke ride on the bending tail.

## Examples

None called good by the owner yet.
