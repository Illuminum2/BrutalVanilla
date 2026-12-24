# rear

An action: rising on the hind legs, to warn or to look around, and dropping
back ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A bear stands up on its hind legs to see and scent over cover; the
forelegs hang, the nose works the air; it drops back heavily.

General knowledge, not measured: a horse rears to throw a rider, to
fight or when frightened. The hindquarters drop and gather, the front
rises until the body stands at about 45 to 70 degrees, the forelegs fold
at the knees and paw; it comes down front first. An untamed horse
throwing a rider often goes straight on into a buck: the front down, the
hind legs kicking out behind.

## Shape

The brown bear's and the polar bear's, 4.3 s:

1. crouch, 0 to 0.3 s (head down, ears back);
2. rise to the reared pose by 1.0 s, ease `in_out`: the body turns 55 to
   60 degrees about the hind hips (`rot(angle, about=HIND_HIPS)`), the
   hind legs turn back by the same angle so they stay upright, planted;
3. hold to 3.65 s, the loop section `[1.25, 3.65]`, with two bursts of
   sniffs (`wave(2.5, 0.25)` on the head) 1.2 s apart so the loop closes;
4. drop back by 4.1 s, ease `in`.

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
rear = { loop = [0.8, 2.0], claims = ["body", "neck", "head", "mane", "tail", "ear_right", "ear_left", "...legs"], marks = { hit = 2.7 } }
```

- The mark `hit` is on the buck, where the hind legs are furthest back. A
  plan that defends itself with this clip says `behind = true`
  ([threats](../../behaviour/working/threats.md)).
- Put the strike as `PAW` and back to `REARED` inside the loop, so the
  seam is the reared pose (kink about 27 degrees per second on the
  forearm: a strike, acceptable).
- Ears back throughout; mane, ears and tail lag 0.06 to 0.1 s.

## What went wrong before

- polar_bear: with a neck box in the head, the brown bear's head
  counter-turn (`-angle + 10`) swung the skull 2.6 texels into the chest;
  `-angle + 30` and the head 1.5 texels out (nose up, scenting) cleared it.

## Examples

None the owner has called good yet: `mobs/bear`, `mobs/polar_bear`.

- **horse** (`mobs/horse/build.py`, `rear`): reared 45 degrees, the
  hind feet within 0.1 texel of the ground.
