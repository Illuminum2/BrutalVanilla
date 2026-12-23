# `gait`: walks from the legs' geometry

Every call of the walk tool and how to read its result. How to choose a gait,
swing and body motion is in [the walk](../../mobs/animating/walk.md#the-walk).
Code: `tools/brutalvanilla/gait.py`.

## Calls of `gait`

```python
from brutalvanilla import gait

walk = mob.animation("walk", 1.0, "loop")
result = gait.walk(mob, walk, gait.WALK, swing=18)
gait.follow(walk, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
print("\n".join(result.lines()))        # while working; leave it out of the final script
```

| Call | Does |
|---|---|
| `gait.walk(model, animation, gait=WALK, swing=None, stride=None, legs=None, lift=1, bob="body", tolerance=0.05, body=None)` | Keys rotation x and position y of every leg (and position y of `bob`), linear, looping. Give exactly one of `swing` (degrees each way at touchdown and lift-off, on the longest leg; shorter legs swing more) and `stride` (blocks per cycle). With `body` (below) it keys all three axes of the legs and of `bob` |
| `gait.body_motion(roll=0, pitch=0, yaw=0, heave=0, surge=0, sway=0)` | The body's motion in the walk, on top of the bob (below) |
| `gait.WALK`, `TROT`, `PACE`, `BIPED_WALK` | Gait tables `{role: (touchdown, duty)}`; give your own for other legs (six legs, a limp) |
| `legs={role: part}` | Which part plays which role; by default from the names: `front_leg_left` is `fore_left`, `hind_leg_right` is `hind_right`, `leg_left` is `left` |
| `gait.follow(animation, part, source, lag, scale, ...)` | A passive part repeats another's motion later and smaller (head, tail, ears) |
| `gait.contacts(model, name, {part: (touchdown, duty)}, stride)` | The foot check for any walk, a hand-keyed one too |
| `gait.measured_gait(model, name, parts)` | The gait table read back from a keyed walk |

## The gait tables

`(touchdown, duty)` per leg, as shares of the cycle: when the foot lands, and how
long it stays down.

| Table | Touchdown | Duty |
|---|---|---|
| `WALK` | `hind_left` 0, `fore_left` 0.25, `hind_right` 0.5, `fore_right` 0.75 | 0.65 |
| `TROT` | Diagonal pairs together, half a cycle apart | 0.45 |
| `PACE` | Legs of one side together, half a cycle apart | 0.45 |
| `BIPED_WALK` | `left` 0, `right` 0.5 | 0.6 |

## What the result says

`result.lines()` starts with the stride: "the game must play N seconds of this
animation per block walked". The [play data](play-json.md) reads the same stride
back from the keys, so the card needs no entry for it. Then, per leg:

| Figure | Means | Aim |
|---|---|---|
| slide | How far the edge a foot stands on moves over the ground per stance | Below 0.3 texel |
| sink | The deepest point below the ground | Below 0.15 texel |
| hover | The highest a foot that is down stands above the ground | |
| swing | The hip's angle range | |
| socket | How far the leg's pivot moves in its parent | |
| down at, duty | When the foot lands, and its share of the cycle, as `measure` reads them: a foot is down while it moves backwards under the body | |

**Warnings** appear in two cases. Give a smaller swing, set the legs apart or
deeper, or pass `bob=None`:

- The fore and hind leg of one side overlap at the ends of their swing. Each is
  taken at its extreme angle, so it may warn where the two never coincide.
- A leg leaves its socket downward by more than its inset into the body, so a gap
  shows.
