# pounce

An action: the leap that ends a rush or a stalk
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory of big cats: it gathers low with the hind feet under it,
often wiggling the hind end, then pushes off with the hind legs; the
forelegs reach forward to grab, it lands on the forepaws. Large cats
drag prey down rather than landing on top, so the leap is short and low.

## Shape

The sabre-toothed tiger's, 3.8 s (after the tiger's in PR #124):

1. **Gather**, to 0.45 s: crouch, legs drawn up into the body (`pos(0, 2.2, 0)`).
2. **The wiggle**, the loop section 0.75 to 1.95 s: the body's yaw
   `between(wave(2.5, 0.3), 0.6, 2.1, fade=0.1)`, four wiggles.
3. **Leap**, 2.3 to 2.85 s: the body turned up about the hind hips, then
   a thrown body's arc, `K() * LEAP_HEIGHT * (1 - ((s - mid) / half) ** 2)`;
   4 texels for a heavy cat, 5 for the tiger.
4. **Land and settle**, to 3.5 s, ease `settle`.

```toml
[play]
pounce = { loop = [0.75, 1.95], claims = ["ear_right", "ear_left", "tail"] }
```

- `Timeline(..., ground=True)` keeps the crouch and the landing out of
  the ground.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
