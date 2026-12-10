# sit

An action: sitting down on the haunches, holding it (the loop section),
standing up ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

General knowledge, cats and dogs: the hind end lowers until the rump
rests on the ground behind the hind feet, the front legs stay straight
and the chest comes up, the head stays level. A cat wraps its tail round
its front feet. Standing up is the same backwards, a little quicker.

## Shape

The domestic cat's 6.0 s: down 0 to 1.0 s, the sitting pose held 1.0 to
5.0 s (the loop section, its own slow breath and one ear twitch inside
it), up 5.0 to 6.0 s.

The pose on a two-box body (chest `body`, `rump` its child) with
one-box legs:

```python
SITTING = (Pose(body=rot(SIT_BODY, about=FRONT_SHOULDERS), rump=rot(SIT_RUMP), head=rot(-SIT_BODY),
                tail=rot(-20, 120, 0), tail_mid=rot(20, 0, 0), tail_tip=rot(20, 60, 0))
           | legs(rot(-SIT_BODY), rot(90 - SIT_BODY - SIT_RUMP)))
```

- The body pitches up about the front shoulders, so the front feet stay
  put; the front legs counter-rotate by the same angle and stay upright.
- The rump bends back against the chest (`SIT_RUMP` negative) so its
  end rests on the ground; the hind legs fold forward to lie flat
  (`90 - SIT_BODY - SIT_RUMP` puts them at 90 degrees to the ground).
- The head counters the body's pitch and stays level.
- Find the two angles by a small search over `pose_report`: the rump's
  lowest point at 0, the legs' at 0, the tail not below either. The cat:
  40 and -15; its kitten, with shorter legs: 35 and -15.
- Claim the body, rump, legs and the tail's upper sections; leave the
  head, ears and tail tip to the ambients.

## What went wrong before

- **A form's shorter legs** (domestic cat kitten, 2026-12): the adult's
  angles left the kitten's tail 1 texel in the ground, and the clip's
  `ground=True` lifted the whole kitten 0.96 texel off the ground to
  make up for it. Keep the angles per form, in the size table.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `sit`).
