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
| Ground | `AnimalRoutines.ground` | `GroundPlan`, `GroundRoutine`, `GroundFood`, `GroundFlee`, `GroundRefuge`, `GroundRestPlace`, `GroundCalls`, `GroundClimb`, `GroundPastimes`, `GroundCrossing`, `GroundWaterWander`, `GroundSeason`, `GroundTime` |
| Water | `.swim` | `SwimRoutine`, `SwimDriver`, `SwimThreats`, `SwimCalls`, `WaterWay`, `WaterHuntDriver` |
| Soaring | `.flight` | `FlightRoutine`, `FlightDriver`, `FlightThreats`, `StoopDriver`, `PerchWatch`, `PerchPastime`, `AirFollow`, `OutOfWater`, `Wings` with `AirSpace`, `Lookout`, `Approach`, `TakeOff`, `Skid`, `FlightClips` |
| On the wing | `.flit` | `FlitRoutine`, `FlitDriver`, `FlitGround` |
| In the crowns | `.climb` | `ClimbRoutine`, `ClimbDriver`, `TreeClimb` |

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
| `BakedRig` | The clips baked per clip and part, so each takes its own weight |
| `AnimalModel` | One species' model as generated |
| `DyedWoolLayer`, `CarriedPreyLayer` | Extra layers |
| `ProjectileUtilMixin` (shared) | Lets rays hit the hit parts |
