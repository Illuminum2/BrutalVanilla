# stalk

A gait: low and slow, bent legs, the body and head low, placed steps
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: the body sinks as far as the legs allow, the
head is held low and level with the eyes on the prey, the ears forward,
the tail low and straight behind with a twitching tip. The feet move in
the walk's order, each placed slowly, the hind foot into the fore foot's
print.

- **Big cats** stalk with the body lowered, the shoulders up and the head
  low and forward in line with the back, eyes fixed; short placed steps in
  the walk's footfalls, slower; ears forward; the tail low and still but
  for the twitching tip; they freeze when the prey looks up (general
  knowledge; the freeze is the game's: it stops the gait).

From memory: a cat creeping up on prey keeps its legs bent, the body and
head low, the head below the shoulders; it places each foot and pauses.

From memory, not checked against references: cats keep the lateral
walk, but the steps are short and placed, the body and head are low and
the head steady, the ears forward, the tail low and still.

From memory of big cats: the body sinks on bent legs, the head is held
low and forward in line with the back, the ears point forward, and each
foot is placed slowly; the cat may freeze mid-step. The tail lies low
and still.

## Shape

`gait.walk` with the walk's table and a small swing; the body low by a
negative heave:

```python
gait.walk(mob, anim, CAT_WALK, swing=14,
          body=gait.body_motion(roll=0.5, pitch=-1, heave=-1.5 * k))
```

- The domestic cat's 2.0 s cycle, twice the walk's: stride 0.24 blocks,
  0.12 blocks a second.
- The head `pos(0, -0.8 k, -0.6 k)`: down and a little forward, level.
- Ears forward (`rot(-10)`); tail `rot(-40)` low behind, its tip
  twitching sideways (`wave` on y).
- `play.json` reads the stride only for `by_distance` names (walk, run);
  stalk is played by time. Write the natural speed into `behaviour.md`
  for the game.

The tiger's, 2.0 s, the walk's footfall table with a smaller swing:

```python
gait.walk(mob, anim, TIGER_WALK, swing=12,
          body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
curve(anim, "head", "position", y=-1.5, z=-0.5)
curve(anim, "head", "rotation", x=-4 + wave(-0.4, 1.0, -0.05))
curve(anim, "ear_right", "rotation", x=-8)       # forward (and the left)
curve(anim, "tail", "rotation", x=12)            # low
curve(anim, "tail_tip", "rotation", y=wave(8, 1.0) + wave(4, 0.5, 0.2))   # only the tip
```

- A constant `heave` below 0 lowers the whole body and the gait tool
  keeps the feet on the ground under it.
- Two periods on the tip (1.0 and 0.5 s) keep the twitch from ticking.

The walk's footfall table with a small swing and a constant lowered,
nose-down body, given to the gait tool (never as keys on the body
afterwards):

```python
gait.walk(mob, anim, LION_WALK, swing=12,
          body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
curve(anim, "head", "position", y=-1.5)
curve(anim, "head", "rotation", x=-3 + wave(-0.4, 1.0, -0.05))
```

- The lion: 2.0 s a cycle, swing 12, ears forward 10, the tail low with
  its tip twitching (`wave(10, 0.5)`).

`gait.walk` with the walk's footfall table and a smaller swing (14
degrees against the walk's 20 to 22), a longer cycle (1.6 s), and the
body lowered and pitched nose down through `body_motion(pitch=lambda t:
-1.0, heave=lambda t: -0.2)`, never as keys on the body afterwards. Then
the head lowered and forward (position y and z about -1 texel), level
against the body's pitch; the tail held lower (rotation x +10 to +18);
the ears forward (-10).

The sabre-toothed tiger's (after the tiger's in PR #124), 2.0 s a cycle,
keyed like the walk with the walk's footfall table:

```python
result = gait.walk(mob, anim, CAT_WALK, swing=11,
                   body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.4 * K()))
curve(anim, "head", "position", y=-1.5 * K(), z=-0.5 * K())
curve(anim, "head", "rotation", x=-4 + wave(-0.4, 1.0, -0.05))
```

- The lower body is a constant `heave` and `pitch` in `body_motion`, so
  the gait tool solves the legs under it; never a body key afterwards.
- A swing about two thirds of the walk's (11 against 16 degrees) and a
  cycle half again as long read as careful steps.

## What went wrong before

- **Travel warnings from the heave** (domestic cat, 2026-12): a heave of
  -1.5 texels draws the legs 1.5 texels up into the body, and the gait
  tool warns of travel about that much. It is the intended crouch; the
  boxes' joint stays hidden.

- **The head pushed forward opened a gap** (lion): `head position z -1`
  pulled the skull 0.82 texel off the chest's front. Lower the head only.

Nothing yet.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `stalk`).

The lynx's (`mobs/eurasian_lynx/build.py`) and the lion's; none the owner has
called good yet.

The lynx's and the ocelot's (2026-12); the ocelot's was approved in the
first round. Neither is called good by the owner yet.
