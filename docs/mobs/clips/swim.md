# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10.

## What the animal does

From memory and the literature, not measured here: fish swim with a wave
that grows towards the tail. A pike (sub-carangiform) bends its rear
half; a white shark or tuna (near thunniform) keeps the front stiff and
sweeps the rear third and the tail. Big fish beat slowly: a cruising
white shark about one sweep each way in 2 s at about 1 m/s.

## Shape

A loop of one beat; each part a `wave` with a growing amplitude and a
later phase towards the tail:

```python
WAVE = {"body": (2, 0.0), "tail": (10, 0.15), "tail_fin": (16, 0.30)}   # degrees, lag
for part, (amount, lag) in WAVE.items():
    curve(anim, part, "rotation", y=wave(amount, beat, -lag))
curve(anim, "head", "rotation", y=wave(-1, beat))   # the head steadies against the sweep
```

- Claims the tail fin and the paired fins, never the body or the tail
  ([what a gait claims](../animating.md#what-a-gait-claims)).
- The stiffer the swimmer, the smaller the body's share: pike body 3 of
  18, white shark 2 of 16.

## What went wrong before

Nothing recorded yet.

## Examples

- The pike (`mobs/northern_pike/build.py`): 1 s beat, fins folded back.
- The white shark (2026-12, `mobs/great_white_shark/build.py`): 2 s
  beat, pectorals held out and rolling 2 degrees; shipped without notes
  on the swim.
