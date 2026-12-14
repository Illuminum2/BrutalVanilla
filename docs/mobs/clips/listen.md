# listen

An action: stopping to hear prey, the head low, the ears working
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge, not checked against footage: small desert cats
(the sand cat above all) hunt by ear. The cat stops, sinks low, holds the
head low and stretched forward and still, and the large ears swing to
each rustle before the head follows; then it stalks, pounces or digs.

## Shape

1. **Way in**, about 0.5 s: sinks into a low crouch (the body about 1.2
   texels down on legs drawn up into it, `ground=True`), the head low and
   forward, level, the ears pricked forward.
2. **The hold**, the loop section, about 3 s: still; the ears swing to
   one side 0.1 s ahead of the head (a negative lag), the head turns about
   20 degrees and tilts about 10 towards them, stays 0.8 s; the same to the
   other side; back to the front. One quick flick of an ear in it.
3. **Way out**, about 0.6 s: rises.

```toml
[play]
listen = { loop = [0.9, 4.1], claims = ["body", "head", "ear_right", "ear_left", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

- The scan goes to both sides and back to the front, so it points no
  fixed way; still, it claims the head, so the game cannot turn it to a
  real noise meanwhile ([alert](alert.md) leaves the head to the game). A
  later mob may prefer to key only the ears and the crouch.
- Claim the legs and the body: the crouch is part of the point, and the
  mob should not walk on while it listens.

## What went wrong before

- **The nose down to the ground** (sand cat, 2026-12, animated note 10):
  the first version pitched the head 28 degrees down over planted legs;
  the reviewer said it "doesn't look like listen". It read as sniffing or
  eating. A crouch with the head level and the ears and head turning to
  each side read as listening.

## Examples

None called good by the owner yet.
