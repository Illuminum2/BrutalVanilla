# pounce

An action: crouch, wiggle, a leap with the front paws reaching, landing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: from the stalk the cat sinks into a crouch,
the hind feet treading and the rump wiggling side to side for a second
or two, the tail tip twitching; then a short low leap, the hind legs
pushing off, the front legs reaching forward and down, the paws landing
first, pinning.

- **Cats** gather low with the hind feet under them, wiggle the hind end
  (treading the hind feet) while they judge the distance, then push off
  with the hind legs; the forelegs reach forward with the claws out to
  grab, the body nearly level in the air; they land on the forepaws, the
  hind feet following (general knowledge; a tiger's leap is low and long
  against a house cat's).

## Shape

The domestic cat's 3.0 s, on [leap](leap.md)'s arc:

1. **Crouch**, 0 to 0.4 s: body `pos(0, -2 k, 0.5 k)`, legs
   `pos(0, 2 k, 0)` (drawn up into it), head low and level, ears
   forward, tail low.
2. **Wiggle**, 0.45 to 1.75 s (loop section 0.6 to 1.6 s): the rump's
   yaw `wave(5, 0.25)`, the tail's sections following with more and
   later (6, 8, 12 degrees; phase -0.1, -0.15, -0.2), all faded in and
   out with `between(..., 0.45, 1.75, fade=0.1)`.
3. **Leap**, take-off at 1.9 s: body pitched up about the hind hips
   (`rot(18)`), the ears flat, the front legs `rot(55)` forward.
4. **Air**, 1.9 to 2.3 s: a parabola of 5 k texels (`g` = 250 texels
   per second squared, a quick light cat); the body levels at 2.06 s and
   tips forward at 2.2 s, front legs reaching (`rot(35)`).
5. **Land**, 2.3 s: the front paws first, the body tipped down about
   them; stand up by 2.8 s (`ease="settle"`), leaving room for the
   tail's lag before the clip ends at 3.0 s.

Claim the ears and the tail; the body is the timeline's.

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

- **A lag past the clip's end** (domestic cat, 2026-12): the tail tip's
  0.18 s lag ran past the clip's end. Put the last pose at least the
  longest lag before the end.

- tiger: the forelegs swinging forward ran 1.5 texels into the head in
  `LEAP` and `AIR`; lifting the head 1.2 to 1.5 texels in those poses
  (`head=rot(-14) + pos(0, 1.5, -0.5)`) lets the paws pass under it
  (`joints`).
- tiger: the game moves the mob; the leap's travel is not keyed.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `pounce`).
