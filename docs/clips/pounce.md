# pounce

An action: the leap onto prey at the end of a stalk or rush
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Cats** gather low with the hind feet under them, wiggle the hind end
  (treading the hind feet) while they judge the distance, then push off
  with the hind legs; the forelegs reach forward with the claws out to
  grab, the body nearly level in the air; they land on the forepaws, the
  hind feet following (general knowledge; a tiger's leap is low and long
  against a house cat's).

## Shape

The tiger's, 3.8 s, `Timeline(ground=True)`:

1. **Gather**, 0 to 0.45 s: `CROUCH` (body 2 down and 1 back, legs folded).
2. **The wiggle**, the loop section 0.75 to 1.95 s: the body's yaw
   `wave(2.5, 0.3)` and the tail tip's `wave(14, 0.3, -0.15)`, four rounds.
3. **The leap**, 2.3 to 2.85 s: `LEAP` (body up 20 about the hind hips),
   `AIR`, `REACH`; the body's height a parabola,
   `5 * (1 - ((t - 2.3 - h) / h) ** 2)` with h half the flight: 5 texels
   in 0.55 s.
4. **Landing**, 2.85 s: `LAND` (front down 8 about the fore hips), ease
   `in`; `settle` back to rest by 3.5 s.

```toml
pounce = { loop = [0.75, 1.95], claims = ["ear_right", "ear_left", "tail", "tail_mid", "tail_tip"] }
```

## What went wrong before

- tiger: the forelegs swinging forward ran 1.5 texels into the head in
  `LEAP` and `AIR`; lifting the head 1.2 to 1.5 texels in those poses
  (`head=rot(-14) + pos(0, 1.5, -0.5)`) lets the paws pass under it
  (`joints`).
- tiger: the game moves the mob; the leap's travel is not keyed.

## Examples

None the owner has called good yet.
