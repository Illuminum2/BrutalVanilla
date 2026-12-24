# `anim`: the animation player

The plain Java library that decides, each frame, how much of which clip plays on
which part; the same code on server and client.
Code: `game/anim/src/main/java/brutalvanilla/anim/`, tests in
`game/anim/src/test/`. How the layers behave, in words, is in
[animating](../../mobs/animating/layers.md#how-the-game-plays-a-clip).

```text
<Name>Play.CLIPS -> AnimRig.of(clips) -> new AnimPlayer(rig, seed)
each tick:   player.tick(now, action)
each frame:  player.update(now, alive, action, distance, speed, locks, frame)
             frame: a list of (clip, part, millis, weight, scaleWeight)
```

## Classes

| Class | Is |
|---|---|
| `PlayData` | The records the generator writes: see [below](#play-data) |
| `Clip` | One clip as the player uses it: length, play mode, claims, loop, stride, marks, hurry, travel |
| `AnimRig` | A mob's clips and parts, numbered; `forGaits(speeds)` picks and re-speeds the gaits of one mode; `checkKeyframes` compares the play data with the real keys |
| `GaitSource` | Who says how strongly each gait shows, and at what time of its clip: `SpeedGaits` from the speed on land and in water, `FlightGaits` from a [flight](../../behaviour/working/flight.md) |
| `ActionState` | One action over time: start, release, hurry, cut; `sample` gives the clip times and weights at a moment. Synced from server to client |
| `Odometer` | Distance walked and speed, the clock of the strided gaits |
| `AnimPlayer` | Gaits as its source weighs them, claims, trims, ambients, gestures, blends |
| `AnimFrame` | The output of one update, reused every frame |

## Play data

| Record | Fields |
|---|---|
| `PlayData.Clip` | name, play, length, loops, parts, claims, anchor, stride, loop start and end, and the rest of [the play file](../mob/play-json.md) |
| `PlayData.Size` | length, height, width, in blocks |
| `PlayData.HitPart` | name, along, bottom, top, width, length |
| `PlayData.Travel` | forward, from, to |
| `PlayData.Hurry` | from, to, least |

`PlayData.rig(clips)` turns the list into an `AnimRig`.

## Blend times

Constants of `AnimPlayer`: `GAIT_FADE`, `GAIT_HYSTERESIS`, `MOVING_FULL`,
`CLAIM_RAMP`, `CUT_FADE`, `GESTURE_FADE`, `DRIVEN_EASE`, `DEATH_FADE`,
`HURRY_CLAIM_SHARE`, `LATE_JOIN`; and `ActionState.HURRY_BLEND`. The class
comment of `AnimPlayer` has the exact rule for claims and weights.
