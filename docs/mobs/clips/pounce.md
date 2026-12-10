# pounce

An action: a cat's leap onto prey
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory, not checked against references: a crouch, the hind end
wiggling, a push off both hind legs with the forelegs reaching, the
landing on the forepaws nose down.

## Shape

The lynx's, 3 s: crouch 0 to 0.4 s; the wiggle as the loop section
(0.6 to 1.6 s, `between(wave(3, 0.25), ...)` on the body's yaw, the tail
following); take-off 1.9 s, ease `in`; flight with the forelegs reaching;
touchdown 0.4 s later; `settle` back to rest by 2.8 s. The body's height
in the flight is a thrown body's parabola added on the timeline
(`g = 8 h / T^2`, about 210 texels/s^2 for both cats).

Scale every vertical offset (the crouch, the legs drawn up into the body)
with the legs' length below the body, so the clip fits forms with
shorter legs: the ocelot keeps its poses in `make_poses(frame)` with `k`
= the legs' length against the adult's.

## What went wrong before

Nothing yet.

## Examples

The lynx's and the ocelot's (2026-12), neither called good by the owner
yet.
