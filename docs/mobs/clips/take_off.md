# take_off

An action from the ground into the air, ending in `fly`'s first pose ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a gull takes off into the wind with a crouch, one or two running steps and a hop on the first strong downstroke.

From memory and a reference (Commons): light birds spring straight up;
heavy ones (vultures, bustards, swans) need a run-up of hops or steps
with hard beats, or drop off a ledge. The wings go up first, then a
hard downbeat lifts the bird.

## Shape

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

## What went wrong before

- Gull: a lagged last key ran past the clip's end (`Timeline` refuses); hold the end pose 0.1 s and lengthen the clip.

Nothing yet.

- None yet.

## Examples

None called good by the owner yet.
