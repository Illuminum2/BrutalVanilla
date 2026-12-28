# Rut fights and plan steps

How rivals fight in the rut, and how a behaviour written as `steps` runs.

## Rut fights

Rut fights (`RutDriver`, #384) of the bison, musk ox, moose, red deer and
reindeer run in the routine, after threats and before everything else. The
urge fills over half a day in the plan's season (provisional) and is gone
outside it and after a fight. The lighter one gives in, by the mass of its
form, so two of one form tie. Nobody is hurt. In the lab set two of them to
`auto idle` near each other and the season to theirs: `auto idle` fills the
urge.

## A second interaction

A second `interact` behaviour on the same interaction, started by `sex_is`
and `now_and_then` alone, is its bout in play (`RutDriver.Play`): the
ibex's `play_spar` next to its `spar`. It runs the fight's steps in any
season and whatever the urge, on average once in its minutes while the
animal is free, and leaves the urge alone. Only the one that starts it
draws; the other joins when it is free and of the forms (provisional, as
the plan does not say). `IbexSparGameTest` shows both clashes.

## The last blocks of a charge

Over the last 3 blocks rivals go straight at each other only where the ground
between them is safe, as a charge does (`StraightWay`). Else they take a path
round, and with none the fight times out.

## Plan steps

A behaviour a plan writes as its own `steps`, outside the threat responses,
has `PlanSteps` (#385), compiled by `tools/steps_plan.py`: one step, either
an action played to its end (the red squirrel's `cache`) or a gait towards
the threat until a time or a `threat_within` (the goblin's `skulk`). Its
`starts` may test `season`, `hunger_below`, `now_and_then`, `threat_within`
and `group_beyond`; anything else is deferred by its key. `GroundRoutine`
runs them between two actions, after the threat responses and any hunt or
meal, and before its drives. A threat, a flight or a climb ends them. A
step towards a threat runs only if the plan's threat responses run.
A `defend` that `ends` by `group_beyond` neither starts nor goes on with
its group further off than that.
