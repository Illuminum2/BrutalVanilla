# walk

The normal gait, played by distance walked
([vocabulary](../../../style/animations.toml),
[the walk](../animating.md)). Draft, 2026-12-10.

## What the animal does

General knowledge: most four-legged animals walk in a lateral sequence,
left hind, left fore, right hind, right fore, a quarter cycle apart,
three feet down most of the time. Cats place each hind foot into the
fore foot's print and keep the head steady and level; the shoulder
blades roll under the skin.

## Shape

`gait.walk` with the table of the real footfalls; the body's motion
small:

```python
CAT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65),
            "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}   # (phase, duty), as the card's legs
gait.walk(mob, anim, CAT_WALK, swing=22,
          body=gait.body_motion(roll=1.0, pitch=0.5, heave=0.15 * k, surge=0.15 * k, sway=0.1 * k))
```

- The domestic cat's 1.0 s cycle on legs 5 texels long: stride 0.37
  blocks, no warning. Its kitten, the same clip on 3-texel legs: 0.22
  blocks a cycle.
- Scale every texel amount by the form's size (`k`, the leg's length
  against the adult's), so one function keys every form.
- The head counters the body: a degree or two of yaw and roll, half a
  degree of pitch.
- A tail held up sways slowly with the cycle, each section later than
  the one before (phase -0.2, -0.25, -0.3).

## What went wrong before

Nothing recorded yet.
- **A slow hop as the walk** (European rabbit, 2026-12-11): a rabbit's normal
  gait is a hop, both hind feet together, the fore feet a tenth of a cycle
  apart, each foot down more than half the cycle
  (`hind 0.0/0.6, fore 0.45 and 0.55/0.55`), swing 20, a 0.7 s hop.
  Pitch and heave as a `wave` of the cycle's length, as in a bound:
  slide 0.03, sink 0.05 texel at most, stride 0.31 blocks on legs 3 and
  4 texels long.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `walk`).
