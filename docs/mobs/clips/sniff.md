# sniff

A gesture: the nose lifts and works the air
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A bear (polar bear) lifts the head into the wind and works the nose in a
few quick small nods; the body does not move. From memory and general
knowledge of bears scenting.

## Shape

The polar bear's, 1.1 s, the head only:

- the lift: `9 * sin(pi * s / 1.1) ** 2` degrees of pitch (nose up), rest
  to rest;
- three nods of 2 degrees on top, 0.2 s each, from 0.3 to 0.9 s.

```toml
[play]
sniff = { every = [6, 20] }
```

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The polar bear's
(`mobs/polar_bear/build.py`, `sniff`) is the first.
