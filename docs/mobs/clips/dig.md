# dig

An action: scraping the ground with the front paws in turn, nose down
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge, not measured: foxes, badgers and other diggers
keep the hind legs planted, tip the front down and scrape with the
forepaws in turn, fast (several strokes a second for a small fox), the
earth thrown back under the belly. The tail is held up out of the way.

## Shape

The fennec's, 2.6 s:

1. **Way in**, 0.35 s: `body=rot(-10, about=HIND_HIPS)`, head down,
   tail up, the front legs `pos(0, 1, 0)` so the lowered front does not
   push them into the ground.
2. **Hold**, the loop section 0.5 to 2.0 s: each forepaw
   `-6 + 24 sin(2 pi (t / 0.3 + phase))` degrees, the two half a period
   apart, with a lift `0.6 max(0, sin(... + 0.25))` texel as the paw
   comes forward; a small nod of the head at the same rate. Five strokes
   of each paw: the section is a whole number of periods.
3. **Way out**, 0.45 s: back to rest.

```toml
[play]
dig = { loop = [0.5, 2.0] }
```

- `Timeline(..., planted=("hind_leg_right", "hind_leg_left"))` keeps
  the hind feet on their spot under the tipped body.
- Fade the strokes in and out with `between(..., fade=0.1)` inside the
  way in and out, so the section's ends lie on the steady part.

## What went wrong before

Nothing yet from a reviewer.

## Examples

None the owner has called good yet.
