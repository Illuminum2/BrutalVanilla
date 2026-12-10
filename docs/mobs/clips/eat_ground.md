# eat_ground

An action: feeding at the ground on food that is not grass
([vocabulary](../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

- **Walrus**: roots in the sea floor for clams, the snout down, sweeping
  side to side, the whiskers feeling; the clams are sucked out (Wikipedia).
  On land this reads as rooting in the ground.
- A bear or badger digs and licks up; a boar roots with the snout.

## Shape

1. **Way in**, about 1 s: the head down (walrus 14 degrees, with an
   offset of 1.5 texels forward and 0.5 down so the neck stays out of the
   chest).
2. **The loop section**: one sweep of the snout to each side (6 degrees
   over 1.8 s) with the chin working six times in it (2 degrees, 0.3 s).
   Ends a whole sweep apart, so the seam has a jump of 0.06 degrees.
3. **Way out**, about 1 s.

```toml
[play]
eat_ground = { loop = [1.2, 3.0], claims = ["head", "jaw"] }
```

## What went wrong before

- **A sweep too wide pushes the neck through the chest** (walrus, 2026-12):
  a yaw sweep of 12 degrees with the head down was a new penetration in
  `joints`; 6 degrees and the forward offset cleared it.
- **The tusks go into the ground** while rooting (walrus): about 1 texel
  at the tips. Kept on purpose, as digging into the sediment.

## Examples

None the owner has called good yet. The walrus's, the bear's, the badger's.
