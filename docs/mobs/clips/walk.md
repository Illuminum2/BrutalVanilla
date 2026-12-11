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

- **A hock read as a knee bent the wrong way** (mule, 2026-12): on a
  hind leg of two plain columns jointed at the hock (y 8), the hock
  flexing hoof-forward in the swing (+25 degrees) looked like a knee
  bending backwards to the reviewer. It is right for every hoofed
  animal (the stifle, the forward-bending joint, sits up in the flank).
  Say so in the hand-over before the reviewer asks.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `walk`).
