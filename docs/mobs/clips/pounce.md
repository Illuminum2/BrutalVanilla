# pounce

An action: crouch, wiggle, a leap with the front paws reaching, landing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the lynx and the lion.

## What the animal does

From memory: a cat gathers low, treads with its hind feet (the wiggle),
pushes off, flies with the forelegs reaching and lands on the forepaws.
A bear's fishing pounce is the same name with a wait in the current.

## Shape

The lynx's poses, scaled: the lion's (legs 10 long) takes the lynx's
(legs 7) positions times 1.4, the rotations unchanged.

1. **Way in**, to 0.5 s: `crouch`, the legs drawn up into the body
   (`rot(6.5) + pos(0, 2.4, 0)` on the lion) as bent knees.
2. **Hold** (loop 0.6 to 1.8 s): the body's yaw `wave(2, 0.3)` and the
   tail tip `wave(12, 0.3)`, the hind end treading.
3. **Way out**: leap at 2.0 s (ease `in`), air, reach, land at 2.5 s, the
   body's height a thrown arc (`LEAP_HEIGHT` 6 texels on the lion), rest
   with a `settle` at 3.05 s. `Timeline(ground=True, loose=("tail",
   "tail_tip"))`.

## What went wrong before

- **A lag past the loop's start kinks the seam** (lion): the tail tip
  lagged 0.18 s arrived at 0.68 s, after the loop start 0.6. Give the
  crouch short lags so every part is there before the loop; moving the
  loop later made the hold shorter than a third of the way out, which
  `check` warns about.

## Examples

None the owner has called good yet.
