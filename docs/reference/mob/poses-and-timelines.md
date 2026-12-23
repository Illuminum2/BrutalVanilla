# `Pose` and `Timeline`

Every call for poses and one-shot clips, and the eases. How to pose a mob
well is in [look before timing](../../mobs/animating/checking-and-tuning.md#look-before-timing-poses).
Code: `tools/brutalvanilla/animate.py`.

## Poses and timelines

A pose gives parts an offset from rest; parts it does not name stay at rest.

```python
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave

CROUCH = Pose(body=rot(-4), head=rot(3))
_RIGHT = Pose(front_leg_right=rot(-36, 0, 8), ear_right=rot(-12, 0, -6))
REARED = Pose(body=rot(60), head=rot(-42), tail=rot(20)) | _RIGHT | _RIGHT.mirrored()
POSES = {"crouch": CROUCH, "reared": REARED}          # module level: preview and measure find them

def rear(animation):
    t = Timeline(animation)
    t.at(0, REST).at(0.15, CROUCH)
    t.at(0.8, REARED, ease="overshoot", amount=0.05, lag={"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15})
    t.hold(until=2.3, lag={})
    t.at(3, REST)
    t.add("body", "rotation", z=between(wave(1, 1), 0.9, 2.3))     # a sway on top of the poses
    for fit in t.write():
        print(fit)                                                 # while working
```

| Call | Does |
|---|---|
| `rot(x, y, z)`, `pos(x, y, z)`, `scale(s)` or `scale(x, y, z)` | A part's offset: degrees, texels, factors; `+` combines them |
| `Pose(part=..., ...)` | The pose; a plain `(x, y, z)` is a rotation |
| `pose.mirrored()` | Left and right swapped: `_left` and `_right` parts trade, rotation y and z and position x change sign |
| `pose.blend(other, amount)`, `pose \| other` | In between (0 is this pose, 1 the other); both poses' parts, the right one's where both name a part |
| `rot(x, y, z, about=(x, y, z))` | A rotation about that point of the model (at rest) instead of the part's pivot: `body=rot(55, about=(0, 10, 8))` rears about the hind hips. Blends keep the point in place all the way; a pose without a point turns about its neighbour pose's point |
| `REST` | Every part at rest |
| `Timeline(animation, planted=(), ground=False, loose=())` | A one-shot (or a loop) as poses at times; `planted=("hind_leg_right", "hind_leg_left")` keeps those legs' soles on their spot at rest through every pose and blend, solved like the walk against the body as keyed (their own poses only matter for stills). `ground=True`, for lying down and rolling: nothing solid sinks into the ground between the poses. Where the body would, the whole mob is lifted, so it rolls over its own edges; where a leg would, the leg is drawn up into its parent. Flat boxes and the parts named in `loose` are left out; `.lifted` says how far each was moved |
| `.at(time, pose, ease="in_out", amount=0.1, lag={part: seconds})` | Reach the pose at `time` from the previous one; a lag makes that part arrive later |
| `.hold(until)` | Stay in the last pose (each part's lag kept unless `lag=` is given) |
| `.add(part, channel, x=, y=, z=)` | Layer formulas of time on top of a part's channel |
| `.write()` | Key everything; returns one fit per channel (below) |

Eases (the game has no easing curves, so each is realised with extra
keys; counts are the keys a 40-degree move over 1 second costs at the
default tolerance, and 3 to 5 for a 10-degree move over 0.5 seconds):

| Ease | Shape | Keys |
|---|---|---|
| `linear` | constant speed | 1 |
| `in` | starts slow: `1 - cos(pi s / 2)` | 6 |
| `out` | ends slow: `sin(pi s / 2)` | 6 |
| `in_out` (default) | slow at both ends: `(1 - cos(pi s)) / 2` | 7 |
| `overshoot` | passes the pose by `amount` of the move and comes back (back-out) | 7 |
| `settle` | arrives fast, then wobbles: past by `amount`, short by `amount²`, still | 10 |
