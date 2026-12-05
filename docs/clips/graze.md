# graze

An action: the head down to plants on the ground, pulling and chewing
([vocabulary](../../style/animations.toml)). Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: the head goes down
and stays there; the animal tears and chews in small nods, sweeps the
head slowly from side to side over the grass, and takes a step now and
then without lifting it.

## Shape

1. **Way in**, about 1 s: the head down, ease `in_out`, ears and hair
   late.
2. **Chewing**, the loop section: nods of 1.5 to 3 degrees, 0.8 s each;
   a sweep to each side on top where the animal does it.
3. **Way out**, about 1 s.

```toml
[play]
graze = { loop = [1.6, 4.8], claims = ["head"] }
```

- **Head and what hangs from it only.** Then the graze plays over the
  walk (`with` in the play data lists the gaits) and the step now and
  then is the game's, not a key on a leg.
- **Every period in the loop section must divide its length.** The
  rhinoceros swept in 3.8 s and nodded in 0.8 s, which never line up;
  the sweep became 3.2 s, four nods, and the loop is one sweep.
- Claim the head (its pose is the point; `sway` and looking rest), not
  the ears, which may flick.
- A long reach opens the neck joint: see
  [clips and gaps](../animating.md#clips-and-gaps).

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The bison's (with a neck filler)
and the rhinoceros's (`mobs/<id>/build.py`, `graze`).
