# fly

Flapping flight ([vocabulary](../../../style/animations.toml)); for a bird
that cannot fly, the rig's `fly` is flapping while it falls. Draft,
2026-12-09.

## What the animal does

A flying bird beats its wings at a rate set by its size (a heron about
two beats a second, from memory). A flightless bird (ostrich, emu) that
falls flaps its spread wings fast and wide and lets the legs dangle.

A chicken cannot fly far: it beats its wings fast and wide to slow a drop
or to jump a few blocks up onto a fence or roost (from memory). A
capercaillie's flight is a heavy whirr up to a low branch.

## Shape

A loop of whole wingbeats on top of a spread pose; claim the wings
(`fly = { claims = ["wing_right", "wing_left"] }`). The common ostrich's:
the wings out to 85 degrees, `wave(25, 0.3)` on their roll, the legs
dangling `wave(6, 0.6)` against each other, the neck and tail following.

A loop of two wing beats; the wings' roll is a formula, `z` on the right
wing and its negative on the left:

- chicken: beat 0.16 s, `50 + 38 * sin(2 pi t / 0.16)`; body pitched up
  `18 + wave(3, 0.16, 0.1)`, head `-14 + wave(2, 0.16, 0.2)` to stay
  level, legs hanging forward -8, tail `12 + wave(4, 0.16, 0.15)`;
- capercaillie: beat 0.3 s, `30 + 25 * sin(...)`, body `4 * sin`, legs
  tucked -35.

`[play]` claims the two wings.

## What went wrong before

Nothing recorded yet.

Nothing yet.

## Examples

None the owner has called good yet. The heron's and the golden eagle's
are real flight; the common ostrich's (`mobs/common_ostrich/build.py`)
is the flightless fall.
