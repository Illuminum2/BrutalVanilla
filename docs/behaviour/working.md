# Working on a behaviour issue

Start from the issue's observable result. A behaviour plan belongs in
`mobs/<id>/behaviour.toml`. A plan issue does not need an art claim or
approval files. Work on a branch from current main. Leave unrelated mob
files alone and follow the repository's review rules.

1. Read the mob's relevant plan rows and the matching entry in
   `style/archetypes.toml`. The plan overrides individual keys. Use the
   [format](plan-format.md) for the field you need. Check the existing
   clips in `mobs/<id>/<id>.play.json` before naming an action.
2. Run `python3 tools/behaviour_check.py check <id>` before and after the
   change. For a solitary ground routine, `python3 tools/ground_plan.py <id>`
   shows what compiles and what is deferred. If the checker passes but
   the compiler rejects a field, report the missing runtime support.
   Keep the intended behaviour in the plan.
3. For bison, with Java 25 and Python 3.11+ on PATH, run from the repo root

   ```sh
   (cd game && ./gradlew :lab:test :lab:runGameTest)
   ```

   The build generates the plan from TOML. Never edit generated classes.
   Use [the lab](../../game/README.md#review) to judge motion. Report
   the changed decision, the scenario, checks and what remains untested.

## What runs today

Only the bison is wired to the lab. Other species can be checked for
compatibility without claiming that they run. The server chooses between
one grass feed, wander, rest and an optional pastime. It reads the ground
speeds, walking radius, hunger and tiredness thresholds, optional day or
night restriction, hold ranges in seconds and pastime interval in minutes.
A step while grazing must be allowed by the clip. Timings for entering and
leaving poses come from play data. Drive rates are provisional.

For a new library capability, start with a failing scenario. Keep shared
selection in `GroundPlan`, movement and action timing in `GroundRoutine`,
and plan validation and generation in `tools/ground_plan.py`. Use the
existing checker for the vocabulary and archetype merge. Add a negative
test naming the invalid key. Never add a species switch to the selector.
Sound playback is outside this first routine.

## High-priority follow-ups

- [ ] [Perception, threats and defence](https://github.com/Illuminum2/BrutalVanilla/issues/263). Test interruption, alarm waking and recovery.
- [ ] Herd coordination and social behaviour. Check separation, regrouping and responses to signals.
- [ ] Seasonal interactions and rival fights. Exercise the bison plan's two-animal clash during the rut.
- [ ] Persistent drives and environmental preferences. Check needs across reloads and choices between suitable places.
- [ ] Automatic game integration for additional species. Run a second mob from its plan without copying bison-specific Java.

## Reproduce a decision

Use the built-in `routine` scene in the review panel or its
[setup](../../game/lab/src/main/resources/brutalvanilla/lab/scenes.json)
as an example. A controlled scene uses a fixed seed. `auto day` starts
hungry, `auto night` tired, `auto morning` rested and `auto idle` with
a pastime due. These are inputs. Use `expect graze`, `expect sleep` or
`expect wallow` to check the actual action reaches its hold, and
`expect awake` to check the animal has stood up. A failed expectation
stops setup after 600 ticks. Inspect `notice`, `mob.behaviour` and
`mob.reason` in the review state. Replay creates a fresh animal.

For example, with `auto day` hunger starts at 0.8. Raising
`behaviours.graze.starts.hunger_above` above that should postpone
feeding. A unit test can compare choices at exactly the same inputs.
The in-game hunger drive continues to rise while the animal waits.
