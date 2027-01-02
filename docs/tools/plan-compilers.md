# Plan compilers

How a `behaviour.toml` becomes the Java plan of a routine, and what each compiler
handles.
Code: `tools/*_plan.py`, `tools/ground_{climb,season,time}.py`,
`tools/threat_start.py`, called by `tools/lab_species.py` (`compile_any`).
The Java side: [kit](../reference/java/kit.md#routines).

```text
behaviour.toml + style/ -> behaviour_check (merge archetype, check)
  -> compile_any: ground, swim, flight, flit, climb; the first that accepts
  -> <Name>Routine.java, and a list of what is deferred
```

A compiler returns the Java expression and the parts of the plan it **defers**:
valid, but not run by the kit yet. It raises `ValueError` when the plan is not of
its kind.

```sh
python3 tools/ground_plan.py bison       # what runs, what is deferred
python3 tools/routine_coverage.py        # every plan: its compiler, or why none takes it
```

Every compiler below takes `<mob>` as its argument where it can run alone.

## One per kind of life

| Script | Kit class |
|---|---|
| `ground_plan.py` | `GroundPlan` |
| `swim_plan.py` | `SwimRoutine` |
| `flight_plan.py` | `FlightDriver.Plan`, soaring birds |
| `flit_plan.py` | `FlitDriver.Plan`, animals on the wing |
| `climb_plan.py` | `ClimbRoutine`, animals of the crowns |

The optional [`[movement]` table](../behaviour/plan-format.md#movement)
requires a compiled ground plan. `lab_species.py` reports a ground
compiler error on that table before trying another driver.
`ground_plan.py` checks measured ground clips against `body_heights.eating`,
requires a compiled climb for `leap` and emits `Wander.withMovement`.
Both registration targets consume this plan. A host runs the trial
only with [the server setting](../behaviour/working/movement.md#select-a-trial).

## Parts they share

| Script | Compiles | Kit class |
|---|---|---|
| `threat_start.py` | What starts a threat response | `ThreatStart` |
| `ground_season.py`, `ground_time.py` | The `season` and `time_is` part of `starts` | `GroundSeason`, `GroundTime.Gate` |
| `steps_plan.py`, `mode_plan.py` | Behaviours written as steps; `change_mode` | `PlanSteps`, `ChangeMode` |
| `pastime_plan.py`, `call_plan.py` | Pastimes; calls | `GroundPastimes`, `GroundCalls`, `SwimCalls` |
| `rut_plan.py` | The fight between rivals | `RutDriver.Plan` |
| `recovery_plan.py`, `young_plan.py` | Recovery from a hit at rest; the young | `HitRecovery` |
| `ground_climb.py`, `water_wander_plan.py`, `air_escape_plan.py` | A ground animal up a tree, on water, on a short flight | `GroundClimb`, `GroundWaterWander`, `AirEscape` |
| `air_threats_plan.py` | A flier's threats and squabbles | `FlightThreats`, `Squabble` |

## Hunting

| Script | Kit class |
|---|---|
| `hunt_plan.py` | `HuntRoutine`, and what a mob is as prey |
| `water_hunt_plan.py` | `WaterHuntDriver.Plan` |
| `stoop_plan.py` | `StoopDriver.Plan` |
| `strike_plan.py` | `StrikeFeed` |
| `dig_plan.py` | `DigOut` |

`food_web.py` prints which hunter may take which prey, as JSON for the lab.
