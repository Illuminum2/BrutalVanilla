# `lab`: the dev mod

The Fabric mod `brutalvanilla-lab`, used only in development: it registers every
species a routine runs, plays scenes, runs the GameTests and takes a tester
through a review in the game.
Code: `game/lab/src/main/java/brutalvanilla/lab/`, `src/client/`,
`src/gametest/`; the agent's side is `tools/lab.py`.

| To | Go to |
|---|---|
| Write a scene file, read the answers, hold a round | [`game/README.md`, Review](../../../game/README.md#review) |
| Run a scene without a window | `python3 tools/lab.py run <file>` ([reproduce a decision](../../behaviour/working.md#reproduce-a-decision)) |
| Run chosen GameTests | [the behaviour work](../../behaviour/working.md#run-chosen-gametests) |

## Classes

| Class | Is |
|---|---|
| `LabMod`, `LabMobs`, `LabCommand` | Registration, the mobs a scene can name, `/lab` |
| `LabAnimal`, `Bison`, `Grazer`, `LabRoutine`, `LabRoutines` | The animals, with a hand-controlled or a planned routine |
| `Scene`, `Step`, `Stage`, `Marks`, `StandIn` | A scene of a review, its setup steps, its pad, stand-ins for food, places and other animals |
| `Review`, `ReviewFolder`, `MobState`, `Json` | The review's state and its files in `lab-review/` |
| `LabWorld`, `AutoWorld`, `LabClient`, `ReviewPanel`, `NoteScreen` | The world it opens and the panel in the game |

The generated species are in `game/lab/build/generated/species` and rebuilt by the
Gradle task `generateSpecies` ([generated classes](generated-classes.md)).
