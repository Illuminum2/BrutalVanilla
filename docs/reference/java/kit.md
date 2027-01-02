# `kit`: the animated mob

The Fabric mod `brutalvanilla-kit`: an entity that plays its clips, the drivers
that make it behave as its plan says, and the renderer.
Code: `game/kit/src/main/java/brutalvanilla/kit/` (server and shared),
`game/kit/src/client/` (renderer), mixins in `kit/mixin/`.
Which behaviour runs today: [the behaviour work](../../behaviour/working.md#what-runs-today).

## The entity

| Class | Does |
|---|---|
| `AnimatedMob` | The entity base: syncs and saves the action, moves, forms and young, owner, riding |
| `MobAnimation` | What a behaviour may ask of it: `move`, `stopMove`, `start`, `play`, `release`, `hurry`, `gesture`, `cut`; marks and phases come back through `listen` |
| `BodyShape` | Collision box and hit parts from `SIZE`, `HIT` and the clips ([body shape](../../../game/README.md#body-shape)) |
| `AnimalSpecies` | One species as [generated](generated-classes.md#lab_speciespy): rigs, plan, forms, childhood |
| `Needs`, `NeedClock`, `NeedRates` | Hunger and tiredness, saved with the mob |

`start` begins an action that holds in its loop until `release`; `play` runs it
through once; `hurry(budget)` leaves within that many seconds; `cut` drops it.

## Routines

`AnimalRoutine` is the interface the game ticks; `AnimalRoutines` makes one for
each kind of plan the [compilers](../../tools/plan-compilers.md) write.

| Kind | Factory | Classes |
|---|---|---|
| Ground | `AnimalRoutines.ground` | `GroundPlan`, `GroundRoutine`, `GroundMovement`, `GroundProgress`, `GroundFood`, `GroundFlee`, `GroundRefuge`, `GroundRestPlace`, `GroundCalls`, `GroundClimb`, `GroundPastimes`, `GroundCrossing`, `GroundWaterWander`, `GroundSeason`, `GroundTime` |
| Water | `.swim` | `SwimRoutine`, `SwimDriver`, `SwimThreats`, `SwimCalls`, `WaterWay`, `WaterHuntDriver` |
| Soaring | `.flight` | `FlightRoutine`, `FlightDriver`, `FlightThreats`, `StoopDriver`, `PerchWatch`, `PerchPastime`, `AirFollow`, `OutOfWater`, `Wings` with `AirSpace`, `Lookout`, `Approach`, `TakeOff`, `Skid`, `FlightClips` |
| On the wing | `.flit` | `FlitRoutine`, `FlitDriver`, `FlitGround` |
| In the crowns | `.climb` | `ClimbRoutine`, `ClimbDriver`, `TreeClimb` |

For the [ground movement trial](../../behaviour/working/movement.md), create the
server routine before the first living tick, including after loading.
If the host creates routines later, call `refreshDimensions()` on
restored scaled young before that first server tick. A young animal
needs its scaled eye position for the first wall check.

For a sleeper that wakes under a low ceiling, override
`AnimatedMob.savedPoseFactory()` to return the same `AnimalRoutine.Factory`
made by `AnimalRoutines.ground` for its form. Save and load use this
factory to check the rest clip. Returning null or wrapping the factory
disables the optional [low posture](../../behaviour/working/movement.md#feeds-and-rest)
on reload. Reading it never starts a routine.

A host can inspect a ground routine without driving it twice.

```java
GroundProgress state = routine instanceof GroundRoutine ground ? ground.progress() : null;
```

An ordinary or manual animal returns no trial state. Keep saving the
usual `Needs` and the entity's own state. The trace is transient.

## Shared by the routines

| For | Classes |
|---|---|
| Hunting and eating prey | `HuntRoutine`, `HuntDriver`, `HuntWay`, `GroupHunt`, `KillCarry`, `PredatorFeed`, `PredatorFeedDriver`, `DigOut`, `DigOutDriver`, `StrikeFeed`, `StrikeDriver`, `Squabble` |
| Threats | `ThreatStart`, `Vigil`, `Glance`, `HerdEscape`, `HitRecovery`, `AirEscape` |
| The group | `HerdObservation`, `SignalDelivery`, `FoodSignal`, `CarriedYoung` |
| Fights | `RutDriver`, `RutEncounter` |
| Written steps and modes | `PlanSteps`, `ChangeMode` |
| The owner | `Owned`, `Tempt`, `Ride`, `Pack`, `ShoulderRideMixin` |
| Walking | `AimNavigation`, `StraightWay`, `SlopePace` |

## What the world tells the animal

A mod passes `AnimalRoutines.World(site, prey, season, rates)`. `GroundSite` says
what a position offers (food, walkable ground, carcasses), `prey` what an entity
is as prey, `season` the season at a place, `rates` how fast needs grow.

## The client

| Class | Does |
|---|---|
| `AnimatedMobRenderer`, `AnimatedRenderState` | One renderer for every mob: textures, forms, coats, hit outlines |
| `AnimatedModel` | The generated model with head look, ear lock and blinking |
| `DrawOrder` | Which box is seen where two lie in one plane ([below](#drawing-order)) |
| `BakedRig` | The clips baked per clip and part, so each takes its own weight |
| `AnimalModel` | One species' model as generated |
| `DyedWoolLayer`, `CarriedPreyLayer` | Extra layers |
| `ProjectileUtilMixin` (shared) | Lets rays hit the hit parts |

## Drawing order

Two faces in one plane flicker, as each box's own matrix rounds its depth
differently. `DrawOrder` gives every box a place and draws it 1/8192 of its
distance nearer to the camera per place below the last. A box moves along the
line of sight, so it stays where it is on the screen, and parts that lie apart
look as before.

**The order** is `DRAW_ORDER` of the generated model (`draw_order` in
`tools/bb2java.py`); the lower place wins:

1. a box that `inflate` lets grow before one that grows less, so that the two
   means agree;
2. else a part's own boxes before those of the parts in it: the body before the
   legs, the head before the ears.

A box takes the first place after those of the earlier boxes within 4 texels
at rest, so boxes far apart share one. A model has nine or
ten places on average, 20 at most.

**The step.** In a simulation of the depth buffer (32-bit float, faces tilted
up to 80 degrees, 1080p), half of the pixels of two such faces were wrong
without an order. With 1/8192 none were at 64 blocks, also on OpenGL without
clip control, whose depth is the coarsest; there 2.6 % were at 128 blocks.
Minecraft's own layers lie 1/4096 apart.

**The price.** A box shows through one that covers it by less than the step
times the places between them: at 16 blocks 0.6 texels at the very most, at 64
blocks 2.4 texels, less than two pixels on the screen.

**`inflate` stays.** It also works in the inventory, whose view has no
distance, beyond 64 blocks, and for boxes that meet in a clip but share a place.

Every pass over the model (blink, dyed wool, hurt, glow, breaking) goes through
the same boxes and so gets the same depth. Shadows and name tags are drawn
apart and are not touched; the last place, mostly a foot's, does not move.
The cost per box and frame is two matrix copies and a scale, without
allocation or a further draw call.

**With other mods.** Sodium writes the boxes itself, but from within
`ModelPart.Cube.compile` and with the pose it is given, so the order holds.
`DrawOrderClientGameTest` passed on 2026-12-26 with Sodium 0.9.2, Iris 1.11.7
(without and with a shader pack), ImmediatelyFast 1.17.1, EntityCulling 1.11.3
and MoreCulling 1.9.1 loaded through `-Dfabric.addMods=<jars>`.
