# pounce

An action: crouch, wiggle, a leap with the front paws reaching, landing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: from the stalk the cat sinks into a crouch,
the hind feet treading and the rump wiggling side to side for a second
or two, the tail tip twitching; then a short low leap, the hind legs
pushing off, the front legs reaching forward and down, the paws landing
first, pinning.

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

## What went wrong before

- **A lag past the clip's end** (domestic cat, 2026-12): the tail tip's
  0.18 s lag ran past the clip's end. Put the last pose at least the
  longest lag before the end.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `pounce`).
