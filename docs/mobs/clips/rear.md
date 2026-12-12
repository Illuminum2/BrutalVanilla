# rear

An action: rising on the hind legs, to warn or to look around, and
dropping back ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-11.

## What the animal does

General knowledge, not measured: a horse rears to throw a rider, to
fight or when frightened. The hindquarters drop and gather, the front
rises until the body stands at about 45 to 70 degrees, the forelegs fold
at the knees and paw; it comes down front first. An untamed horse
throwing a rider often goes straight on into a buck: the front down, the
hind legs kicking out behind.

## Shape

The horse's times for a 3.4 s clip:

1. **Up**, 0 to 0.6 s: the body turns about the hind hips
   (`rot(45, about=HIND_HIPS)`), the hind legs turned back by the same
   angle (`rot(-45)`) so they stay upright under it, feet on the ground;
   forelegs forward and shins folded (`rot(-90)`). Ease out.
2. **Pawing**, the loop section, 0.8 to 2.0 s: two strikes of the
   forelegs (forearm 40 -> 10 degrees, shin -90 -> -60), from the reared
   pose back to it.
3. **Down**, to 2.35 s, ease in: the weight falls.
4. **Buck**, to 2.7 s: the body pitched -14 about the front hips, both
   hind legs back 40 degrees, the tail up; back to rest at 3.3 s.

```toml
[play]
rear = { loop = [0.8, 2.0], claims = ["body", "neck", "head", "mane", "tail", "ear_right", "ear_left", "...legs"] }
```

- Put the strike as `PAW` and back to `REARED` inside the loop, so the
  seam is the reared pose (kink about 27 degrees per second on the
  forearm: a strike, acceptable).
- Ears back throughout; mane, ears and tail lag 0.06 to 0.1 s.

## What went wrong before

Nothing recorded yet.

## Examples

- **horse** (`mobs/horse/build.py`, `rear`): reared 45 degrees, the
  hind feet within 0.1 texel of the ground.
