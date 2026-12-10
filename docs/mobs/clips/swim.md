# swim

A gait played by time: moving through water
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

Differs by animal; take it from `behaviour.md`:

- Brown bear: a dog paddle, all four legs in walk order, the head held up.
- Polar bear: the big forepaws stroke in turn, the hind legs trail
  together straight back and steer; only the head and a strip of the
  back show (Wikipedia, Polar bear).

## Shape

The polar bear's, 1.2 s a cycle (both strokes), all formulas:

- `front_leg_left`, `front_leg_right`: `x = 12 + wave(32, 1.2, -phase)`,
  phases 0 and 0.5;
- hind legs: `x = -50 + wave(4, 0.6)`, `z = +-3`: trailing back, a small
  flutter;
- body: `x = 2 + wave(1, 0.6)`, `z = wave(2, 1.2)` (a roll with each
  stroke); head `x = 10 + wave(2, 0.6)`: held up.

## What went wrong before

- polar_bear: trailing hind legs at -62 degrees and a 38-degree stroke
  pushed the legs' tops 2 texels into the body (`joints`); -50 and 32
  brought them to the brown bear's 1.4.

## Examples

None the owner has called good yet: the brown bear's (`mobs/bear`) and the
polar bear's (`mobs/polar_bear`).
