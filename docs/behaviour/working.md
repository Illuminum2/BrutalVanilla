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
3. With Java 25 and Python 3.11+ on PATH, run the behaviour scenes on the
   mob from the repo root, without opening the game:

   ```sh
   python3 tools/lab.py run --kind behaviour --mob <id> --verbose
   ```

   It prints what the animal chose, when and why, and whether each
   scene's expectations held. Write a [scene](#reproduce-a-decision) for
   your change and run it with `python3 tools/lab.py run <file>`. Once it
   is right, keep it as a GameTest in `ReviewGameTest`.
4. While editing, run only the [GameTests you touch](#run-chosen-gametests).
   Before review run `(cd game && ./gradlew :lab:test :lab:runGameTest)`,
   or let CI do it, which splits them over three machines. The build
   generates the plan from TOML. Never edit generated classes. Report
   the changed decision, the scenario, checks and what remains untested.
5. Ask a person only what they alone can judge: whether it looks natural,
   reads clearly and feels right to play with. Never ask them to confirm
   what a test or the decision log already shows, such as whether a hit
   lands, a box has the right size or a response starts at its distance.
   Show them [the scenes](../../game/README.md#review) of that kind only:
   `python3 tools/lab.py scenes --kind behaviour --mob <id>`.

### Try the reference animals

After [setup](../setup.md), use Java 25 with the Python environment
active. Start at the repository root. The first run uses the ordinary
routine. The second runs the same animal with movement and defence
trials enabled in a new server process.

```sh
python3 tools/behaviour_check.py check african_bush_elephant
python3 tools/behaviour_check.py check red_squirrel
(cd game && ./gradlew :lab:test :lab:runGameTest -PgtFilter='*african_bush_elephant_game_test*')
(cd game && BV_MOVEMENT=trial BV_DEFENCE=trial ./gradlew :lab:runGameTest -PgtFilter='*african_bush_elephant_game_test*')
(cd game && BV_MOVEMENT=trial BV_DEFENCE=trial ./gradlew :lab:runGameTest -PgtFilter='*red_squirrel_game_test*')
```

Look for a required test count and no failures. The
[elephant plan](../../mobs/african_bush_elephant/behaviour.toml) binds
the measured grazing reach. The [squirrel plan](../../mobs/red_squirrel/behaviour.toml)
adds a short crossing between supports. Compare [movement and feeding](working/movement.md),
[climbing](working/climbers.md) and [defence](working/threats.md#forward-strike-trial).
The [migration guide](../../.agents/skills/mob-behaviour-migration/SKILL.md)
covers ownership, the evidence for each action and independent review.

### Run chosen GameTests

A class with a `@GameTest` runs by itself; no list needs an entry. A test's
id is its class and method in snake case, and `*` and `?` are wildcards:

```sh
(cd game && ./gradlew :lab:runGameTest -PgtFilter='*otter*')
(cd game && ./gradlew :lab:runGameTest -PgtFilter='*otter_dives*' -PgtRepeat=100)
gh workflow run check --ref <branch> -f filter='*otter*' -f repeat=10
```

The second runs each a hundred times in one server, the third on CI, ten times
over, and nothing else. Its summary says how many failed and how. Use them for
anything that depends on chance, and to compare two branches.

The seeds and ids of the animals a test's code spawns go by its name and the
repeat, and it always lies the same way across its chunks, which tick out to its
`padding`. So a failure on some repeats should come again in the next run: find
its cause, in the test or in the animal, before you widen a bound. Not seeded are
the level's own `random`, animals born or spawned while the world ticks, and the
place in the world, which goes by the tests that run beside it.

`HuntStatsGameTest` measures and tests nothing: without the environment variable `BV_HUNTS` it passes at once. With
`BV_HUNTS='24;all;all'` (hunts each; pairs; terrains) and `-PgtRepeat` of at least their product, each repeat is one
hunt on flat ground, on a slope with the prey above or below, or in a wood, and logs a `HUNT|` line. Its animals live
as in a game (`LabAnimal.asInGame`): on a slope they stroll up and down it, which the lab's own do not. The AOA
repository's `experiments/2026-12-animal-review/hunts.py` runs it and sums the lines up.

Never commit a filter, and never start the full check to see one test. A filter
that matches no test fails.

## What runs today

The lab automatically registers plans that compile with the solitary ground
templates. Summon one with `/summon brutalvanilla-lab:cattle` on grass.
Additional animals start automatically and answer threats where their plan
compiles them (the musk ox and the donkey). The review, its scenes and `/lab` work on
every one of them. A plan the ground templates refuse is tried as a
swimmer (`tools/swim_plan.py`), a soaring bird (`tools/flight_plan.py`),
a flier (`tools/flit_plan.py`) and an animal of the crowns
(`tools/climb_plan.py`), and registered with that driver; see below. On the ground the server chooses between
its feeds, wander, rest and any number of pastimes. It reads the ground
speeds, walking radius, hunger and tiredness thresholds, the times of day
each feed, wander and rest may start, hold ranges in seconds and pastime
interval in minutes.
A step while grazing must be allowed by the clip. Timings for entering and
leaving poses come from play data. Drive rates are provisional.

| Page | Covers |
|---|---|
| [Owners and the player](working/owner-and-player.md) | tempt with an item, owner, shoulder, greet, ride, carry a chest, dye |
| [Ground movement trial](working/movement.md) | opt-in fields, host settings, progress, contact, branch crossings and replay |
| [Feeding](working/feeding.md) | food, places and the lab's marks, food in water and shallows, several feeds, rests and wanders |
| [Home, rest and time of day](working/home-rest-and-time.md) | home and range, rest and waking, time of day |
| [Ground, water and changing mode](working/ground-and-water.md) | walkable ground, running tires, cross water, change mode |
| [Pastimes, groups, calls and hibernation](working/pastimes-groups-and-calls.md) | pastimes, follow the group, calls, hibernate |
| [Forms and young](working/forms-and-young.md) | forms, young fliers, birth, growing up |
| [Threats](working/threats.md) | sensing, alert and alarm, warn and defend, fear and waking, deferred responses, flee beside warn or defend, hurrying out an action, flee, flee with the group, refuge |
| [Escapes, distress and noise](working/threat-answers.md) | into the water, near or far from a place, answers as steps, short flights, boldness and defence, armour, death, distress, hunters come to distress, the noise of a hunt |
| [Swimmers](working/swimmers.md) | zones, food and wandering, diving and breath, rest ashore, threats, depth of the zones, groups, pastimes and nesting, walk on the bank, calls, in the lab |
| [Fliers](working/fliers.md) | soaring, carrion from the air, compiler and lab, stoop, threats in the air, at the rest place, flitting |
| [Flight](working/flight.md) | using it, the model, take-off and landing, data of a species, what is sent, the clips of a flight, budget |
| [Terrain](working/terrain.md) | reading it, rules for a planner |
| [Climbers and carried young](working/climbers.md) | animals of the crowns, carried young, ground animals that climb |
| [Carrion, the food signal and fishing](working/carrion-and-fishing.md) | carrion, the food signal, wait and strike, the bear's fishing |
| [Rut fights and plan steps](working/rut-and-steps.md) | rut fights, a second interaction, the last blocks of a charge, plan steps |
| [Hunting on the ground](working/hunting.md) | choosing prey, ambush, pursuit and kill, stalking and being seen, giving way to a warning, group hunts, strike at prey beside a feed, compiler and lab, carry a kill and return to it |
| [Hunting in the water](working/water-hunters.md) | chase and death roll, sharks and orcas, carry a kill and return to it, lurk, compiler and lab |

When a change alters what runs, change the page of its area.

For a new library capability, start with a failing scenario. Keep shared
selection in `GroundPlan`, movement and action timing in `GroundRoutine`,
and plan validation and generation in `tools/ground_plan.py`. Use the
existing checker for the vocabulary and archetype merge. Add a negative
test naming the invalid key. Never add a species switch to the selector.
Sound playback is outside this first routine.

## High-priority follow-ups

- [x] [Perception, threats and defence](https://github.com/Illuminum2/BrutalVanilla/issues/263). Test interruption, alarm waking and recovery.
- [ ] Herd coordination and social behaviour. Check separation, regrouping and responses to signals. Regrouping by `follow_group` runs ([#327](https://github.com/Illuminum2/BrutalVanilla/issues/327)); group membership and signals do not.
- [ ] Seasonal interactions and rival fights. Exercise the bison plan's two-animal clash during the rut.
- [x] [Persistent drives](https://github.com/Illuminum2/BrutalVanilla/issues/353). Hunger, tiredness and the urge of the rut or to nest are saved with the animal.
- [ ] Environmental preferences. Check choices between suitable places.
- [x] Generate lab entities for compatible plans and test cattle on the server.

## AI issue batches

Use the [live queue](https://github.com/Illuminum2/BrutalVanilla/issues/375)
for priorities and coverage and the [claim rules](../../CONTRIBUTING.md#game-and-behaviour-work)
for independent components and integration.

Implement what the plan already says. For example, `any` needs at least
one matching condition and `state = "feeding"` identifies a feed. Test its trigger and
the hunger change. Ask about competing priorities only when the records
leave them open. See [questions and new issues](../../AGENTS.md#questions-and-new-issues).

In the lab, defer an unsupported optional behaviour by name and condition
when a working basic routine remains. Keep dependent responses together.
Preserve the plan and all gates. Report a missing required routine as
unsupported. Never count a deferred behaviour as demonstrated.

After adding a template, run `cd game && ./gradlew :lab:generateSpecies --rerun-tasks`.
Report newly supported species and remaining gaps together in the handoff.
Keep component tests separate from combined lab replays and human verdicts.

## Reproduce a decision

Use the built-in `routine` scene in the review panel or its
[setup](../../game/lab/src/main/resources/brutalvanilla/lab/scenes.json)
as an example. A controlled scene uses a fixed seed. `auto day` starts
hungry, `auto evening` hungry at night, `auto night` tired at night, `auto tired` tired by day,
`auto morning` rested, `auto idle` with a pastime due and `auto dusk` or `auto dawn` the same
at that time. `season autumn`
sets the season; without it the season is unknown, but for `auto live`, which
takes it from the calendar (`GroundSeason.at`, #385). These are
inputs. Every one is set at noon (6000 ticks), but `auto evening` and `auto night`
at midnight (18000); `auto live` follows the level's clock. Use `expect graze`, `expect sleep` or
`expect wallow` to check the actual action reaches its hold and any declared box height, and
`expect awake` to check the animal has stood up. A failed expectation
stops setup after 600 ticks. `"mob": "<id>"` in a scene names its animal,
the bison without one. `lab-review/decisions.jsonl` has every change of
`behaviour` and `reason` with its tick in the scene. Replay creates a
fresh animal.

`expect` needs the mob to have a clip of that name. `behaves <behaviour>`
waits for the routine's choice instead, so it also works for a mob without
a clip for it (the musk ox has none for `alert`). The built-in
`routine` scene uses the merged rest schedule. Unrestricted sleepers
get the full hold to wake by themselves. For a shorter test through
sleep onset, see [quick rounds](../lab-rounds.md). For explicit rest
hours see the [lab replays](../../game/lab/src/gametest/resources/brutalvanilla/lab/test/rest-hours-scenes.json).

For example, with `auto day` hunger starts at 0.8. Raising
`behaviours.graze.starts.hunger_above` above that should postpone
feeding. A unit test can compare choices at exactly the same inputs.
The in-game hunger drive continues to rise while the animal waits.

For threats, the `threat-*` scenes put a stand-in wolf ahead of the
animal (`threat 20`), walk it in or out (`approach 7`, `retreat 22`), let it
bite (`hit`) or take it away (`remove`). `neighbour 5` puts a sheep, which
is no threat. `behaves alert`, `expect warn` and `expect attack` wait for
each response, and `expect calm` waits until none runs. The `flee-*`
scenes do the same for an animal that runs: `python3 tools/lab.py scenes
--kind behaviour --mob donkey`.

`threat-wakes` and `flee-asleep` lay the animal down at its plan's rest
place and hour, then check that the wolf gets it up. The lab fits them to
the compiled plan: `behaves flee` becomes the name of the flee a wolf that
near starts, and a flight to a refuge gets the time of its stay. Both are
left out for a mob only a hit wakes (no `wake_above`), and `flee-asleep`
for one with no flee from a wolf (none, only from a heavier threat, or a warn
or defend that is more specific there, as the ostrich's).
