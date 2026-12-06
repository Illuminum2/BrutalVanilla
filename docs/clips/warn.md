# warn

An action: the threat display before an attack
([vocabulary](../../style/animations.toml)). Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: a large animal that
means to charge lowers its head and shows its weapon, lays the ears
back, raises the tail, snorts, and stamps or paws with one forefoot. It
may keep that up for a while, and then charges or gives way.

## Shape

1. **Way in**, about 0.5 s: into the threat pose, tail and ears a little
   late. A snort (a `twitch` of the head, 9 degrees) may follow at once.
2. **The stamp or the pawing**, the loop section: the whole display as
   it goes on, every stamp and snort of a round, 1 s or more. The rhinoceros
   lifts the right forefoot in 0.3 s and brings it down in 0.15 s with
   ease `in`, so it hits fast; the loop runs from a landing to the
   fourth after it.
3. **Way out**, about 1 s: a last snort, then back to rest.

```toml
[play]
warn = { loop = [0.9, 2.7], claims = ["tail", "ear_right", "ear_left"] }    # four stamps
```

- Claim the tail and the ears: held up and laid back, they are the
  point of the pose. Leave the head free, so the game keeps it turned at
  the threat.
- A stamp moves a leg, so no gait plays under it and the mob stands.
- The rush is `run` and the hit is `attack`: neither is in this clip.

## What went wrong before

- **Threat, rush and hit in one clip** (`charge`; rhinoceros, 2026-12):
  the game could not hold the threat or time the hit. The clip's first
  1.6 s became this action unchanged.
- **A sliver between the stamps** (rhinoceros 0.45 s, bison 0.4 s;
  2026-12): the loop was one stamp, with the first stamp in the way in
  and the last stamp or snort in the way out. Every stamp and snort is
  in the hold
  ([actions and loop sections](../animating.md#actions-and-loop-sections)).
- **A stamp kinks at the seam by design** (rhinoceros): `measure` prints
  a kink of 242 degrees per second on the stamping leg, because the loop
  ends on the hit. That is the stamp, not a fault; the jump is 0.

## Examples

None the owner has called good yet. The bison's paws (`mobs/bison/build.py`,
`warn`), the rhinoceros's stamps.
