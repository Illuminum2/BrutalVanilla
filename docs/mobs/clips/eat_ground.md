# eat_ground

An action: eating something on the ground, here a carnivore at a kill
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory: cats crouch over the kill and tear with tugs up and back,
the head tilted to shear with the side teeth.

## Shape

The lynx's, 4 s: into the crouch by 0.6 s, the loop section 1.0 to 3.0 s
with tugs (`wave(6, 0.5)` pitch, `wave(5, 0.5)` yaw, `wave(8, 1.0)` roll
on the head), back to rest by 3.9 s. The legs planted.

## What went wrong before

- **The head down into the forelegs** (ocelot, 2026-12): with short legs
  and a head 42 degrees down, `joints --animation eat_ground` showed the
  head 1.2 texels into both forelegs. Moved the head 1.9 texels forward
  in the pose instead of 0.4.

## Examples

The lynx's and the ocelot's (2026-12), neither called good by the owner
yet.
