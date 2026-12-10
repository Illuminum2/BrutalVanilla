# stalk

A gait: approaching prey low and slow
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory, not checked against references: cats keep the lateral
walk, but the steps are short and placed, the body and head are low and
the head steady, the ears forward, the tail low and still.

## Shape

`gait.walk` with the walk's footfall table and a smaller swing (14
degrees against the walk's 20 to 22), a longer cycle (1.6 s), and the
body lowered and pitched nose down through `body_motion(pitch=lambda t:
-1.0, heave=lambda t: -0.2)`, never as keys on the body afterwards. Then
the head lowered and forward (position y and z about -1 texel), level
against the body's pitch; the tail held lower (rotation x +10 to +18);
the ears forward (-10).

## What went wrong before

Nothing yet.

## Examples

The lynx's and the ocelot's (2026-12); the ocelot's was approved in the
first round. Neither is called good by the owner yet.
