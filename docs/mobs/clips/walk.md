# walk

The normal gait, played by distance ([vocabulary](../../../style/animations.toml),
[the walk](../animating.md#the-walk)). What holds for every walk is in
animating; this note holds the cases the gait tool does not cover.
Draft, 2026-12-10.

## What the animal does

Most four-legged animals walk with a lateral sequence: use `gait.walk`.
A frog hops even at its slowest: all four feet land together, it sits
most of the cycle, and pushes off together.

## Shape

**A hop** (common frog): `gait.walk` needs legs that hang straight
down, one box each, so a hop is a timeline:

- Cycle 0.6 s, duty 0.6, stride 8 texels (0.5 blocks).
- While it sits, the body slides back linearly by stride x duty / 2 each
  way, so the planted feet move back exactly as fast as the ground goes
  by; `read_stride` reads 0.5 back and `measure` shows slide 0.
- In the air the body travels forward again. Its height is a formula on
  top: `height * sin(pi * clip((t - off) / air, 0, 1))`, 2.5 texels.
- Nose up 6 degrees at the push, down as it comes in; arms forward for
  the landing.

`run` is the same with a longer stride and higher arc (`run.md`).

## What went wrong before

- A hind foot that hangs from its heel behind the hip drives its toes
  into the ground when the hip turns forward-down (2 texels on the frog).
  In a short hop keep the foot level, the heel turned by minus the hip's
  angle, and stretch only part-way.

## Examples

None the owner has called good yet.
