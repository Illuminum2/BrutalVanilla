# browse

An action: eating leaves, shoots or tall plants above the ground while
standing ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

General knowledge: a browser reaches its neck up or out to the branch,
pulls with the head and chews. A camel chews with the lower jaw
grinding from side to side; deer and moose bend only the neck down to a
shrub or tall grass.

## Shape

The dromedary's 5.0 s: the neck up and out in 1.0 s (the lower neck
30 up, the upper neck 8 forward, the head 14 down to stay level), hold;
the loop section 1.2 to 4.0 s: two pulls of 1.4 s (the head back up 8
degrees, the neck 3 down) and four chews of 0.7 s on the jaw
(`y=wave(6, 0.7)`, `z=wave(2, 0.7, 0.25)`, full from 1.0 to 4.3 s so
both ends of the section match); back to rest by 4.9 s.

The moose's (`mobs/moose/build.py`, `browse`) bends the neck down
instead, with chewing on the muzzle.

- Claim only the neck, head and jaw: the legs and body stay free, so it
  plays over standing and the walk.
- The chew's period must divide the loop section, or the seam jumps.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
