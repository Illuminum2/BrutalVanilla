# sniff

A gesture: the nose lifts and works the air in quick small nods
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

General knowledge: an otter lifts its nose and sniffs the air often; a badger sniffs with the
nose dipped towards the ground. Up or down follows where the animal finds what it smells for.

## Shape

- The otter's 1.2 s: `curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2,
  fade=0.35))`: up 7 degrees, three nods of 2.
- The badger's 1.4 s, down: `x=between(-9 + wave(2.5, 0.2), 0.0, 1.4, fade=0.4)`.
- `sniff = { every = [6, 20] }`.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet.
