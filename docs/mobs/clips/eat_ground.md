# eat_ground

An action: biting, tearing at or swallowing food lying on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge: a meat-eater or omnivore lowers the front and
the head to the food, bites, tugs it up and back with a twist of the
head, and chews; it lifts the head to swallow at the end.

## Shape

1. **Way in**, 0.5 to 0.6 s: the front low (`body=rot(-10,
   about=HIND_HIPS)` and a little down), the head about 45 degrees
   down; `Timeline(..., planted=LEGS)` keeps all four feet on their
   spot.
2. **Hold**, the loop section: tugs `x=wave(6, 0.5, -0.25) + 6` and a
   twist `z=wave(7 to 8, 1.0)`, faded in and out with `between`; at
   least two seconds, a whole number of the periods.
3. **Way out**, 0.5 s: the head comes up.

```toml
[play]
eat_ground = { loop = [0.75, 2.75], claims = ["head"] }
```

## What went wrong before

Nothing yet from a reviewer.

## Examples

None the owner has called good yet. The lynx's (4 s, loop 1.0 to
3.0 s), the skunk's (4 s, nosing, bites and chewing in one round) and
the fennec's (3.6 s, loop 0.75 to 2.75 s).
