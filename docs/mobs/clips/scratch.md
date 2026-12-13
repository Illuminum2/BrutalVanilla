# scratch

An action: scratches itself with a foot or flipper
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

The animal stops, shifts its weight off one side and scratches the neck
or flank with that side's foot in quick bursts. Walruses scratch with the
fore flippers and even with the hind flippers on land (from memory).

## Shape

1. **Way in**, about 0.8 s: the lean (walrus: body rolled 10 degrees about
   the left foot of the chest, the head tilted into it, the right fore
   flipper up at 40, -20, 55).
2. **The loop section**: a burst of strokes and a pause. The strokes are
   one-sided, so the burst starts and ends with no speed:

   ```python
   burst = lambda s: np.where((s >= 1.0) & (s <= 2.0), 16 * np.sin(np.pi * s / 0.25) ** 2, 0.0)
   ```

   four strokes in 1 s, then 0.4 s still: `loop = [1.0, 2.4]`.
3. **Way out**, about 0.8 s.

Plant the three feet that carry the weight (`planted=...`).

## What went wrong before

- **A two-sided stroke kinks the seam** (walrus, 2026-12): `10 * sin(...)`
  starts at full speed, a kink of 240 degrees per second; the one-sided
  `sin ** 2` made it 30.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `scratch`).
