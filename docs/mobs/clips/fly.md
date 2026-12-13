# fly

Flapping flight ([vocabulary](../../../style/animations.toml)); for a bird
that cannot fly, the rig's `fly` is flapping while it falls. Draft,
2026-12-09.

## What the animal does

A flying bird beats its wings at a rate set by its size (a heron about
two beats a second, from memory). A flightless bird (ostrich, emu) that
falls flaps its spread wings fast and wide and lets the legs dangle.

## Shape

A loop of whole wingbeats on top of a spread pose; claim the wings
(`fly = { claims = ["wing_right", "wing_left"] }`). The common ostrich's:
the wings out to 85 degrees, `wave(25, 0.3)` on their roll, the legs
dangling `wave(6, 0.6)` against each other, the neck and tail following.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The heron's and the golden eagle's
are real flight; the common ostrich's (`mobs/common_ostrich/build.py`)
is the flightless fall.
