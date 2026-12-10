# fly

A gait: flapping flight, or for a bird that cannot fly, flapping while it
falls or hops up ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

A chicken cannot fly far: it beats its wings fast and wide to slow a drop
or to jump a few blocks up onto a fence or roost (from memory). A
capercaillie's flight is a heavy whirr up to a low branch.

## Shape

A loop of two wing beats; the wings' roll is a formula, `z` on the right
wing and its negative on the left:

- chicken: beat 0.16 s, `50 + 38 * sin(2 pi t / 0.16)`; body pitched up
  `18 + wave(3, 0.16, 0.1)`, head `-14 + wave(2, 0.16, 0.2)` to stay
  level, legs hanging forward -8, tail `12 + wave(4, 0.16, 0.15)`;
- capercaillie: beat 0.3 s, `30 + 25 * sin(...)`, body `4 * sin`, legs
  tucked -35.

`[play]` claims the two wings.

## What went wrong before

Nothing yet.

## Examples

None yet.
