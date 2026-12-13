# swim

Moving through water ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09, from the
otter, with the beaver's before it.

## What the animal does

From memory (Fish 1994 on the river otter): at the surface a semi-aquatic mammal paddles with the
hind feet in turn, the front paws tucked to the chest; fast under water the otter's legs lie back
and body and tail undulate up and down. A beaver paddles with the hind feet and steers with the tail.

## Shape

The otter's 1 s loop, every formula with a period of 1 s so it closes:

- hind legs `x=-30 + wave(25, 1.0)`, the left half a period later (`phase 0.5`);
- front legs tucked back, `x=-60 + wave(3, 1.0)`;
- body `x=wave(2, 1.0)`; head held up against it, `x=8 + wave(-2, 1.0, 0.05)`;
- the undulation runs back: tail `x=-12 + wave(8, 1.0, -0.15)`, tip `x=wave(12, 1.0, -0.3)`.

```toml
[play]
swim = { claims = ["tail", "tail_tip"] }   # the tail drives it
```

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet: the otter's and the beaver's (`mobs/<id>/build.py`, `swim`).
