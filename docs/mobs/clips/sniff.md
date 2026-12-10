# sniff

A gesture: the nose lifts and works the air
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory: a short lift of the head, two or three quick small nods.
A badger sniffs nose down at the ground instead.

## Shape

One formula on the head's pitch, rest to rest:
`between(7 + wave(2.5, 0.25), 0.0, 1.2, fade=0.35)` for a cat lifting
its nose (positive is up); the badger's dips with `-9 + wave(2.5, 0.2)`
over 1.4 s. `every = [6, 20]` in `[play]`.

## What went wrong before

Nothing yet.

## Examples

The badger's and the ocelot's (2026-12), neither called good by the
owner yet.
