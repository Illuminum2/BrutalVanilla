# The walk and the other gaits

From leg swing to stride, what the body does, and how the game changes gait.

## The walk

A leg is one box turning about its hip pivot. While a foot is down, the
edge it stands on must stay where it landed while the body moves forward;
that fixes the hip angle at every moment. A box leg rolls over its sole
(heel when reaching forward, toe when reaching back), so its hip must be at
`h(theta) = L cos(theta) + c |sin(theta)|` (L: pivot height above the sole,
c: pivot to the edge it stands on). `gait.walk` keeps the hip there by
moving each leg's pivot a fraction of a texel (position y); the part
common to all legs goes to the body as a bob. Geometry, not physics: a leg
of two parts (a knee) is not covered; keep one box per leg as vanilla does.

**The swing angle is the input.** The game plays a keyframed walk by
distance walked, not by time, so the feet stay planted for any stride:
the stride is a matter of look, and the look is the legs' swing. You give
the swing in degrees each way; the tool derives the stride from it, the
legs' geometry and the duty factor.

| Mob | Swing each way |
|---|---|
| Heavy, thick-legged (bear, cow) | about 14 to 20 degrees |
| Light, long-legged (deer, fox) | up to about 30 degrees |

Starting points from one test mob (a bear: ±30 degrees read as scissoring
wedges, ±16 to 21 calm and vanilla-like); correct them by experience. Lift:
1 texel by default.

### The body in the walk

The legs hang from the body, so a tilt keyed on the body afterwards moves
the feet (on the test bear half a degree of pitch slid them 0.6 to 0.8
texel). Give the body's motion to `walk` instead, which solves the legs
under it:

```python
result = gait.walk(mob, walk, gait.WALK, swing=16,
                   body=gait.body_motion(roll=2, pitch=1.5, heave=0.4, surge=0.4, sway=0.3))
```

While a foot is down its sole stays on its spot on the ground, rolling over
its edges (fore and aft, and sideways); the leg tilts on all three axes so
its pivot stays where the body carries it, and what a rigid leg cannot
reach (mostly height) is taken up by moving its pivot in the socket.
Between steps the leg goes over smoothly. Legs may hang from the body or
from the root. Each amount is optional and 0 by default (0 gives exactly
the keys of a walk without `body`); a number is the amplitude each way, in
degrees (roll, pitch, yaw) or texels (heave, surge, sway), phased from the
gait's footfalls:

- **roll** and **sway**, once per cycle: the side with more feet down is up
  (the body vaults over its planted legs and drops towards the swinging
  ones) and the mass moves towards it;
- **yaw**, once per cycle: the nose turns towards the side whose fore foot
  is down (the other shoulder reaches forward);
- **heave**, **pitch** and **surge**, twice per cycle: just after each fore
  footfall (0.05 cycle, the leg taking the weight) the body is lowest and
  the nose lowest, and an eighth of a cycle later the body is furthest back
  (it brakes on landing and pushes off after). Legs without fore and hind
  use every footfall.

A negative amount turns its phase over. For your own shape give any
function of time instead of a number: `roll=wave(2, 1.0, 0.1)`, or any
`f(t)`; it must repeat over the animation. These are on top of the bob,
which the legs' geometry already gives.

| Mob | roll | pitch | heave | surge | sway | yaw |
|---|---|---|---|---|---|---|
| Heavy (bear, cow) | 2 | 1 to 1.5 | 0.3 to 0.4 | 0.3 to 0.5 | 0.2 to 0.3 | 0 to 1 |
| Light (deer, fox) | 1 | 0.5 to 1 | 0.2 | 0.2 | 0.1 | 0 to 1 |

The heavy row was tried on one bear (all feet slide under 0.05 texel, sink
under 0.05); the light row is a guess. Correct them by experience.

With `body`, the result adds per leg its **compensation**: the largest extra
pitch, yaw and splay (degrees) and the extra travel of its pivot in the
socket (texels). Warnings appear above 4 degrees of yaw or splay (a box leg
visibly leans or twists under the body), above 0.75 texel of travel, and
when the leg leaves its socket downward by more than its inset: give less
of what the warning names. The body's keys sit on `bob` (default `body`);
key nothing else on its rotation or position. Head, tail, ears and fur
follow the body as before: `gait.follow(walk, "tail", "body", lag=0.1,
scale=(0, 0, 0.5))` repeats the roll late and smaller, and `curve` adds
their own swings.

**What the body can do in a walk, and what not.** It can roll, pitch, yaw,
heave, surge and sway, by any curve, as long as the legs can follow: about
2 degrees of roll and pitch and half a texel of heave and surge on a bear's
10-texel legs; more makes the legs lean visibly or slide in their sockets
(the warnings). It cannot bend the legs (one box per leg, no knee), turn
the walk into a curve (the game turns the whole mob; a walk is straight),
or change the stride within the cycle. When a contributor asks for more
than that, say so with those limits, offer the largest amounts without
warnings plus more motion on head, tail and fur, and record the request.

Choose the gait from the animal: `WALK` (lateral sequence) for most
four-legged animals walking slowly, bears included; `TROT` for dogs,
horses and deer at medium speed, never bears; `PACE` for camels and
giraffes. The legs must hang straight down at rest and stand on y = 0.
`walk` refuses an animation that already has keys on those parts.

### A gait in the game

In the game a gait is played by the distance walked, one cycle per
stride, so the feet match the ground at any speed; the keys are never
scaled. Each gait has a natural speed, its stride divided by its length,
and the game uses the gait whose natural speed is nearest the mob's, by ratio
([below](#the-gait-changes-with-speed)). While the mob starts and stops,
the gait fades in and out over about a quarter of a second and the feet
slide a little.

### The gait changes with speed

An animal does not move its legs one way at every speed. As it goes
faster it changes gait, and the faster gait has another order of
footfalls; it is not the walk played quicker. A horse walks, trots,
canters and gallops; a bear walks and then lopes; a hare walks a few
steps and otherwise bounds. The fast end is not one thing either: a
canter becomes a gallop as the stride grows, a gallop has a leading leg
the animal changes, some animals gallop in two orders (transverse and
rotary), and a deer may trot, gallop or bound stiff-legged from the same
start.

For the clips this means:

- **`walk`, `trot` and `run` are separate clips**, each with the
  footfall table, stride and body motion of the real animal at that
  speed (`behaviour.md`, `## Gait`: which gait at which speed). Never
  make the run from the walk's table with a longer stride. Write a table
  of your own where the tool has none (a gallop, a bound).
- **The game changes gait while the mob moves.** It picks the clip by
  the mob's speed and fades from one gait to the next over about a
  quarter of a second, keeping the place in the cycle: a mob that starts
  to run passes through walk and trot on the way up and again when it
  slows. Begin every gait's cycle with the same foot landing (the tool's
  tables begin with the left hind foot), so the legs agree during the
  fade.
- **One clip per name.** `run` is the gait the animal uses most at its
  running speed. Another fast gait that makes the animal (a stot, a
  bound next to a gallop) is a motion of its own in the vocabulary, with
  a line in `behaviour.md` on when the animal uses it.
