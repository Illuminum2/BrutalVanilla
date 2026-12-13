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

Most four-legged animals walk in a lateral sequence; birds walk with the
two legs half a cycle apart, both feet down at each change (general
knowledge). A bird's leg bends backwards at the ankle: the shank folds
back as the foot lifts and swings out straight before it lands.

General knowledge: most four-legged animals walk in a lateral sequence (a hind foot, then the
fore foot of the same side), each foot down about 60 to 70 % of the cycle. Mustelids (otter,
badger) walk this way with the back slightly humped and the head low.

Most quadrupeds walk lateral-sequence: each hind foot is followed by the
fore foot of the same side, with a duty factor of 0.6 to 0.8 (three feet
down most of the time). Pinnipeds that walk on all fours (the walrus, sea
lions) do the same, with the hind flippers turned forward under the body
and the belly close to the ground; the heavy body rolls over the planted
side (Wikipedia, walrus and sea lion articles; the rest from memory).

- **Big cats** walk in a lateral sequence (hind foot, then the fore foot
  of the same side), duty factor about 0.65, the hind foot landing close
  behind where the fore foot was. The shoulder blades roll up and down
  with each fore step, the body sinks onto each fore foot, the head hangs
  low and level and nods little, the tail hangs low and swings slowly, a
  beat behind the hips (references: Wikimedia Commons walking tiger
  sequences; general knowledge; the 0.65 is an estimate).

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

`gait.walk` with the animal's table and a swing; for a bird with the shank
in a part of its own (`foot_right`), fold it in the swing only:

```python
WALK_GAIT = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
gait.walk(mob, anim, WALK_GAIT, swing=20, body=gait.body_motion(roll=1.5, heave=0.2, surge=0.2, sway=0.15))
# -30 * sin(pi * u) ** 2 on foot_<side> rotation x while u, the share of the swing, runs 0..1; 0 while down
```

- `gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1, pitch=0.6, heave=0.1,
  surge=0.15))`, 1 s loop: the otter's 2-texel legs (3 tall, 1 in the torso). Slide 0.01 texel,
  sink 0.02, no warning; the stride is only 0.17 blocks a cycle on legs this short.
- Head `x=wave(1.5, 0.5, -0.1), y=wave(2, 1.0, 0.5)`; tail `x=wave(2, 0.5, -0.25),
  y=wave(7, 1.0, -0.2)`, a second tail part a further 0.1 period late.

```python
WALK = {"hind_left": (0.0, 0.75), "fore_left": (0.25, 0.75),
        "hind_right": (0.5, 0.75), "fore_right": (0.75, 0.75)}
result = gait.walk(mob, anim, WALK, swing=14,
                   body=gait.body_motion(roll=1.2, heave=0.3, surge=0.3, sway=0.15))
gait.follow(anim, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
```

- Short, thick legs want a small swing: 14 degrees on 9-texel fore legs
  (the walrus, 0.9 s cycle).
- The body's roll is limited by the hind legs' splay: legs under a wide
  body tip outward with the roll.

The tiger's, 1.2 s, stride 0.55 blocks:

```python
TIGER_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65),
              "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
gait.walk(mob, anim, TIGER_WALK, swing=18,
          body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3, sway=0.2))
curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.12), y=wave(2.5, 1.2, -0.1), z=wave(-1.0, 1.2, -0.05))
tail_follow(anim, 1.2, x=(2, 3, 4), y=(6, 8, 10), phase=-0.2)   # each segment 0.08 to 0.1 later
```

- The roll is what reads as a cat's shoulder walk; keep the head's nod
  smaller than a hoofed animal's (1.5 against the bison's 4 degrees).
- A three-segment tail swinging with a growing lag per segment reads as
  a curve running down it.

## What went wrong before

Nothing recorded yet.

- **A shank fold read as a foot still down** (common ostrich, 2026-12):
  `measure` counts a foot as down while its lowest corner moves backwards;
  a fold shaped `sin(pi u)` swung the toes back faster than the leg carried
  them forward, and `measure` read slide 1.8 texels and duty 0.69. Shaped
  `sin(pi u) ** 2` (starting slowly) the slide is 0.05 at 30 degrees in the
  walk and 0.11 at 75 in the run.

Nothing yet.

- **Roll 2 splayed the hind legs** (walrus, 2026-12): `gait.walk` warned
  of a hind leg splay of 5.7 texels. Roll 1.2 removed the warning; slide
  0.03 to 0.08, sink at most 0.10.

- tiger: `measure` gave slide 0.02 and sink 0.01 texel at swing 18;
  the forelegs push 1.1 texels into the chest at full swing (`joints`), an
  overlap the owner accepted as the shoulder.
- tiger: a form with shorter legs (the cub) keeps the same footfalls and
  swing; scale the body motion's heave, surge and sway (texels) by its
  legs' length against the adult's, never the angles.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `walk`).
