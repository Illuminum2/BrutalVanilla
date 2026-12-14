# ear_flick

A gesture: one ear flicks back and returns
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: animals with mobile
ears (cattle, deer, horses, bears less) flick one ear at a fly or a
sound, a fast move back and out and a quick return, many times an hour,
without lifting the head.

## Shape

Two clips, `ear_flick_right` and `ear_flick_left`, each 0.4 s and its
own ear only:

```python
for side, sign in (("right", -1), ("left", 1)):
    anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
    curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 10 * sign))
```

- Back 15 to 20 degrees and out about 10; `twitch` adds the small
  rebound. Heavier, rounder ears (a bear's) flick less far.
- `every = [3, 10]` in the card's `[play]`: the game picks the side and
  the moment.
- An action whose point is the ears' pose claims them (`alert`, `warn`),
  and no flick plays meanwhile.

## What went wrong before

- **A small pop** (bison, the prototype's run in the game, 2026-12-05):
  the flick showed a slight jump. Its cause is open; write it here when
  it is found.
- **Cats swivel, they do not tip back** (domestic cat, 2026-12): the
  bison's back-and-out flick read as "the wrong direction, odd" on a cat.
  A cat turns the ear's opening out about its own upright axis and back:
  `y=twitch(0.03, 30 * sign, 0.25) + twitch(0.24, 10 * sign, 0.18)` (two
  swivels), with `x` 6 and `z` 4 degrees of tip. 45 degrees of yaw was
  "too intense"; 30 is right on 2x2 ears.
- **Which way is back** (European rabbit, 2026-12-11): on an ear that
  stands up from its pivot, +x tips it back (the squirrel's and the
  rabbit's `twitch(0.05, 18)`); the example above with -18 tips it
  forward. Check the sign on your ear.

## Examples

None the owner has called good yet. The bison's is the figures above.

The rhinoceros's (2026-12): back 15 and out 10 on a tube ear that rests
leaning back 10 degrees. Which sign is "back" depends on how the ear's
box sits on its pivot: on the rhinoceros it is `+x`, on the bison `-x`.
Check it in numbers (the ear's tip moved 0.95 texel towards the tail),
not from the example's signs.

The hippopotamus's (2026-12): a 2x2 ear twirls twice in 0.5 s, back 25
and out 12, two `twitch`es of 0.18 s at 0.04 and 0.24 s, as a hippo
throws water off after surfacing.
The domestic sheep's (2026-12): a flat ear sticking out sideways, a
twitch of 20 degrees back and 10 up in 0.4 s, one clip per side.
