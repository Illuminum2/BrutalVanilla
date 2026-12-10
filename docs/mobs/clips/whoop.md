# whoop

An action: the long-distance call, a series of whoops with the head
held low ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

The spotted hyena (general knowledge, Wikipedia): it lowers the head
almost to the ground, the mouth a little open, and calls a series of
whoops, each rising in pitch; the head lifts a little with each one.
It whoops standing, walking or lying; the clip is the standing call.

## Shape

The hyena's, 6.4 s:

1. **Way in**, 0 to 0.7 s: head and neck down about 32 degrees, the
   front dipping 3 degrees about the planted hind hips; the head reaches
   2.5 texels forward so the skull clears the front legs.
2. **Whooping**, 0.9 to 5.7 s: four whoops of 1.2 s,
   `between(4 + wave(-4, 1.2), 0.9, 5.7, fade=0.3)` on the head's pitch.
   The loop section, 1.2 to 4.8 s, is three whole whoops inside the
   fades, so neither the value nor its speed jumps at the seam.
3. **Way out**, 5.7 to 6.3 s: back to rest.

```toml
[play]
whoop = { loop = [1.2, 4.8], claims = ["head"] }
```

- `Timeline(planted=legs)`: the front dips without the feet sliding.
- No jaw part: the open mouth would pop out of the muzzle; it can be a
  texture swap later.

## What went wrong before

- **A loop section on the fades** (hyena): `[0.9, 5.7]`, where the
  envelope of `between` starts and ends, closed in value but kinked
  11.7 degrees per second; three whole periods inside the fades kink 0.3.

- **The skull swept back into the front legs** (hyena): a head turned
  down about a pivot at the top of the chest's front swings its lower
  back corner backwards. Reaching the head forward in the pose
  (`pos(0, 0, -2.5)`) with a hidden neck filler in the chest's front
  fixed it.

## Examples

None the owner has called good yet.
