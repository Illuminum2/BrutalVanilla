# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory: a raptor stands on its prey and tears with the beak, tug,
tug, pull up and back; a vulture has no prey under its feet and thrusts
its long bare neck deep into the carcass instead, the wings half open
against the others; a carnivore on four legs tears with the head low
and the forelegs braced. All swallow with the head raised, in jerks.

## Shape

1. **Way in**, about 0.5 s: tipped forward, the head (or neck) down.
2. **The hold**, the loop section: two rounds of bite with small tugs
   (a `wave(8, 0.24)` on the head's pitch) and a pull up and back, one
   every 1.2 s, from the bottom of a bite to the bottom of the next.
3. **Way out**: the head up to swallow in jerks (a fast `wave` on the
   neck or head), then rest.

```toml
[play]
eat_ground = { loop = [0.72, 3.12], claims = ["neck", "head"] }
```

- With a neck part, the reach is the neck's: slide it out of the body
  along its own line (a position offset) as well as tipping it, so the
  head reaches the ground without tipping the body far.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The golden eagle's (tearing under
its feet) and the griffon vulture's (the neck into the carcass).
