# take_off

An action from the ground into the air, ending in `fly`'s first pose ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a gull takes off into the wind with a crouch, one or two running steps and a hop on the first strong downstroke.

From memory and a reference (Commons): light birds spring straight up;
heavy ones (vultures, bustards, swans) need a run-up of hops or steps
with hard beats, or drop off a ledge. The wings go up first, then a
hard downbeat lifts the bird.

From memory: a crouch, a spring off the legs with the wings raised high,
a hard first downbeat while the feet are still down, then one or two
quick beats with the legs trailing. A light bird is airborne in under a
second; a heavy one takes longer and runs.

## Shape

A mark `leave` names the second at which the feet leave the ground. From there the
[flight model](../../behaviour/working/flight.md#take-off-and-landing) carries the bird
and its gaits show the beats, so only the crouch and the push before the mark are seen
in the game.

Poses on a Timeline, as the golden eagle's, plus the running steps as a formula on the legs:

```python
t.at(0, REST).at(0.15, UNFOLD, ease="in").at(0.35, RAISED, ease="out", lag=tips)
t.at(0.55, PUSH, ease="in", lag=tips).at(0.8, LIFT, lag=tips).at(1.0, BEAT, ease="in", lag=tips)
t.at(1.3, GLIDE, lag=tips).hold(until=1.4, lag={})        # room for the lagged tips
steps = between(wave(25, 0.3), 0.05, 0.5, fade=0.05)
t.add("leg_right", "rotation", x=steps)
t.add("leg_left", "rotation", x=lambda u: -steps(u))
```

- It must end exactly in `fly`'s pose at 0 s; `check` warns by how many degrees it is off.

Rest, the wings opened out from the flank, a crouch with the wings
high, one or two downbeats on the ground (the vulture lifts the whole
bird 1.5 texels with each, as hops: a position on the body and both
root legs), a level beat with the legs trailing, ending exactly in the
glide pose.

- Golden eagle: unfold, crouch with wings raised, two heavy downbeats, 1.6 s.
- Pipistrelle (a bat): crouch on the wrists, hop up 2 texels as the wings
  open past level, two quick beats as a formula on top, 1.0 s; the
  hand's lag must arrive inside the clip (end the last pose at 0.95 s
  with a 0.05 s lag).

Poses on a timeline, the parrot's 0.9 s: `CROUCH` 0.15, `RAISED` (wings
high) 0.3, `PUSH` (first downbeat, body forward and up) 0.45, a beat up
and down 0.6 and 0.72, `fly`'s frame 0 at the end. The eagle's 1.6 s is
the same with heavier poses.

- The last key must be exactly `fly`'s first frame, with no lag on it
  (a lagged part arrives after the clip's end and the timeline refuses).

## What went wrong before

- Gull: a lagged last key ran past the clip's end (`Timeline` refuses); hold the end pose 0.1 s and lengthen the clip.

Nothing yet.

- None yet.

## Examples

None called good by the owner yet.
