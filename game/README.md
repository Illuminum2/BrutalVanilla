# Game

The game side of BrutalVanilla, as source: what a mob needs to run in Minecraft
26.3 (Fabric Loader 0.20.1, Java 25, Mojang names). See the
[behaviour design](../docs/behaviour/design.md), sections 1, 6 and 11.

| Folder | What it is |
|---|---|
| `anim/` | The animation player: plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client, and `PlayData`, the form the generator writes play data in. Plain Java, package `brutalvanilla.anim` |
| `objects/` | The procedural object library: trees, fallen trees and boulders as blocks with abstract roles, from a species definition, a seed and an age, and the review process that serves them as JSON. Plain Java, package `brutalvanilla.objects`; see [its README](objects/README.md) |
| `kit/` | Fabric mod `brutalvanilla-kit`, the generic game side of an animated mob. Server: `MobAnimation` (a move and an action: start, play, release, hurry, cut; marks as events; the `with` rule) on `AnimatedMob`, which syncs the action, keeps one waiting, travels and saves a held action, and its `BodyShape` (below). Client: `AnimatedMobRenderer` and `AnimatedModel` over the generated classes, with head look, ear lock and blinking (eyes shut while sleep holds), a [drawing order](../docs/reference/java/kit.md#drawing-order) for faces in one plane, and the hit shapes drawn as outlines when the mod turns them on. Carries `anim` in its jar |
| `lab/` | Dev-only Fabric mod `brutalvanilla-lab` with the [reference bison](../docs/behaviour/working.md), server GameTests and an in-game [review](#review). Use `/lab auto` for live autonomous behaviour and `/lab manual` to take back control within 32 blocks. |

## Build and test

Needs JDK 25 and Python 3.11 or newer. Gradle comes from the wrapper here.

```sh
cd game
JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew test
```

| Command | Does |
|---|---|
| `./gradlew test` | JUnit: the player's timing (`anim`), the object library (`objects`), the bison's play data and the scene files (`lab`) |
| `./gradlew :objects:reviewJar` | The object review process, `objects/build/libs/objects-0.1.0-review.jar` ([objects](objects/README.md)) |
| `./gradlew :lab:runGameTest` | The kit's server GameTests on the bison, and the review's (scenes, stage, records) |
| `./gradlew :lab:runClientGameTest` | Renders the bison grazing, checks every form's drawing order and every mob's blink pair and the eyes awake, asleep and waking (also on the orca and the pipistrelle, which only the tests build), and opens the lab's world with no input (the review panel's shot); shots go to `lab/build/run/clientGameTest/screenshots/` |
| `./gradlew :lab:runClient` | The game, straight into the lab's world with its review ([Review](#review)) |

Build output stays in the ignored `build/` folders.

## Generated classes

`tools/bb2java.py` turns a mob's `<mob>.bbmodel` and `<mob>.play.json` into
three classes: the model geometry and the keyframes (client) and the play data
(both sides, a `PlayData.Clip` per clip, the rig as `RIG` and the play data
format as `FORMAT`). The lab runs `generateSpecies` at build time with
Python 3.11+. It compiles compatible plans, generates server and client
registration and extracts base and blink textures. Generated files stay
under `lab/build/generated/species`. What the generated classes need at run time: `anim`
(`AnimRig`, `PlayData`) and Minecraft's own animation and model classes.

A mod of its own gets the same species with
`python3 tools/lab_species.py --mod <java package> <namespace> <out dir>`:
`main/` with the plans, play data and `Animals.all(world)`, a list of
`AnimalSpecies` to register; `client/` with the models and
`AnimalModels.all()` for an `AnimatedMobRenderer` each; and `resources/` with
the textures. `world` (`AnimalRoutines.World`) says what the mod's blocks and
entities are to the animals: its `GroundSite`, what each entity is as prey, the
season at a place, and how fast they get hungry and tired (`NeedRates`, the
lab's by default). The mod's entity extends `AnimatedMob`, makes its
`AnimalRoutine` on its first server tick and passes ticks, marks and signals to
it, as the lab's `LabAnimal` does. As it makes the entity, on both sides, it
gives it the species' `ride` (`AnimatedMob.rides`). It also counts and saves the age of its
young and calls `growUp()` once that reaches the species' `childhood`. With many animals loaded, a `searchPause` in
the site keeps those that found no food or place from looking again each walk.

## Gait previews and selection

From the repository root, run `python tools/gait_preview.py heron .scratch/heron`.
Each animated WebP shows the requested gait. The file name includes the
target speed and the gait selected from rest. Pull requests changing a
model, plan or play file include these previews. CI compares mismatches
against the base revision. It does not simulate hysteresis or pathfinding.

A generated class exposes a rig per planned mode, e.g. `HeronPlay.FLY_RIG`.
`RIG` defaults to ground or the first available mode. Mode rigs keep the
same clip indices. Strided gaits advance by distance. Other gaits use
elapsed seconds and their plan speeds for selection. Given the other rigs
(`AnimatedMob.movesBy`), a mob moves in its swim gaits in water and in its
fly or climb gaits without gravity. They fade in like any other gait.
On a trunk the climb gait is flat too, and `BodyTurn` turns the animal to it
([climbers](../docs/behaviour/working/climbers.md#on-the-bark)).
Navigation in air and water remains the controller's responsibility.

For the [forward strike trial](../docs/behaviour/working/threats.md#forward-strike-trial)
the server selects the planned gait directly, including when another
gait has the same speed. In the held gait byte a positive value keeps the
usual hold, zero releases it and a negative value selects the same
one-based clip index by absolute value and drives its phase by distance.
A timed gait then uses its planned speed times the length of one cycle
as its stride. Keep both sides on the same kit and animation library.

Both the ground movement and defence trials cast the usual eye ray in
loaded, ticking chunks. Even with defence off, if your game
overrides `hasLineOfSight` to ignore particular players, return the same
eligibility in `AnimatedMob.mayDefendAgainst(Player)`. This method
defaults to true and can veto a player even after commitment. It should
only check eligibility. The kit checks cover, creative and spectator mode.

## Body shape

A mob's size is the card's `size` (standing, in blocks), which reaches the
game through the play data as `<Mob>Play.SIZE`, and its hit parts the card's
`[hit]`, as `<Mob>Play.HIT`; nothing is typed in Java.
`BodyShape.of(SIZE, HIT, CLIPS)` builds what the game uses, the same for every
mob. How to shape them is in [hitboxes](../docs/mobs/hitboxes.md).

- **One collision box**, square: side `max(width, 0.5)`, height
  `max(height, 0.5)`. The minimum keeps small and thin mobs hittable (a
  standing eagle gets a slightly generous box rather than an exact one).
- **At most two hit parts**, hit-only boxes placed along the body's facing,
  so at most three boxes in all. The card's `[hit]` shapes them (the bison's
  head from the chin to the horn tips, clear of the ground, and its rump).
  Without `[hit]`, a mob gets a part as wide and high as the box at both ends
  when its length overhangs the box by at least 0.5 at each end (`(length -
  side) / 2 >= 0.5`), from the end back to the box (a copy of the box where
  the overhang is shorter than its side). A part keeps its length on the
  axis nearest the facing and its width on the other, so it is exact at the
  four quarter turns.
- **A lower box while an action holds**: an action with `height` in `[play]`
  (the bison's sleep 1.4, wallow 1.2) lowers the box when its hold starts and
  raises it when the action leaves the hold (a release, a hurry or a cut), as
  soon as the standing box is free of blocks; until then it stays low and
  tries again each tick. The parts come down by as much as the box, stopping
  at the ground, so none sticks up out of the lying body.
- **A part moved while an action holds**: an action with `hit` in `[play]`
  (the bison's graze and warn lower the head part) gives that part its own
  place when its hold starts and its standing place back when the action
  leaves the hold. The server sets it on the phase event and syncs it to
  clients; it is never placed per tick, and not lowered with the box.

Setting up a mob: keep `public static final BodyShape SHAPE =
BodyShape.of(<Mob>Play.SIZE, <Mob>Play.HIT, <Mob>Play.CLIPS)`, size the entity
type with `.sized(SHAPE.side(), SHAPE.height())`, and pass `SHAPE` as the last
argument of the `AnimatedMob` constructor. The parts are hit by the crosshair,
arrows and other projectiles and the spear's reach through one mixin on
`ProjectileUtil`; nothing else (collision, suffocation, pushing) sees them.
Vanilla only looks at entities whose box lies within a block of the ray; the
same mixin widens that search by two more blocks, so a part reaches at most
2.9 past the collision box (`BodyShape.REACH`; `tools/assets.py check`
refuses more, for the card's parts and the derived ones).

## Review

The lab is a review in the game: a tester goes through **scenes** (one animal
in one situation on a stage made for it) and answers each scene's yes / no
questions with the arrow keys; an agent reads the answers from files and can
change the scenes while the game runs. No commands.

### The tester

`./gradlew :lab:runClient` opens the **lab's world** by itself (made the first
time: superflat, creative, cheats on, always midday and clear, peaceful, no
mobs but the scene's) and skips the first-start screens on the way. In the world
a panel at the top left shows the scene (`Scene 3 / 11`), what to look at, the
question, the animal's state (action, phase, gait, box height), what its
routine chose and why, and the keys:

| Key | Does |
|---|---|
| Left / Right | The scene before / after (builds its stage, puts a fresh animal on it, places you at its camera) |
| Up / Down | Answers the question yes / no, then the next question, then the next scene |
| R | Replays the scene from the start, you staying where you are |
| N | A note to the question shown: type, Enter saves, Escape drops |
| H | Shows or hides the hit boxes (shown at the start) |
| Enter, twice | Ship: done with this round |

The keys can be changed under Controls, *Lab review*. The `/lab` command
(`walk`, `trot`, `run [blocks]`; `start`, `play <action>`; `release`;
`hurry [budget]`; `cut`; `exit <mode>`) is still there for trying things by
hand.

### The files

All in `lab-review/` in the game directory (`lab/run/lab-review/` under
`runClient`):

| File | Holds |
|---|---|
| `feedback.jsonl` | Appended, one JSON object per line: `kind` (`answer`, `note`, `ship`), `scene`, `question` and `text` (the question as shown; null for a ship or a note after the scene's last question), `answer` (`yes`, `no` or null), `note`, `time` (UTC, ISO 8601), `player`, and `mob`, the animal at that moment: `mob` (its id), `behaviour` and `reason`, `action` (or null), `phase` (`none`, `in`, `hold`, `out`, `hurried`), `gait` (`stand` with no move), `boxHeight`, `hitParts`, `playFormat`, `labVersion` |
| `state.json` | The review now, rewritten when it changes (at most once a second): `updated`, `scene`, `question`, `setUp`, `mob`, `scenes` (`source`, and `error` for a broken scene file), `tester` (`present`, `name`), `answered`, `open`, `shipped`, `notice` |
| `decisions.jsonl` | What the animal chose, a line per change, started afresh with each review: `scene`, `mob`, `tick` (in the scene), `behaviour`, `reason`, `action` |
| `scenes.json` | The agent's scenes, replacing the lab's own while it is there |

```json
{"kind":"answer","scene":"asleep","question":"box","text":"Has the box come down with it, ...","answer":"no","note":null,"time":"2026-12-14T09:30:04.873Z","player":"Dev","mob":{"mob":"bison","action":"sleep","phase":"hold","gait":"stand","boxHeight":1.4,"hitParts":true,"playFormat":3,"labVersion":"0.1.0","behaviour":"manual","reason":"manual"}}
```

### Scenes

A scene file is a list of scenes (the lab's own:
`lab/src/main/resources/brutalvanilla/lab/scenes.json`):

```json
{
  "id": "stand-up",
  "title": "Waking under a roof",
  "what": "The animal sleeps under a roof of slabs too low to stand under, and is woken. ...",
  "stage": [{"piece": "roof", "height": 1.5, "size": 5}],
  "setup": ["stand", "start sleep", "wait hold", "wait 20", "release"],
  "camera": "side",
  "questions": [{"id": "stays-low", "text": "While the roof was there, did it stay low, ...?"}]
}
```

`id` is one word, `title` a few words, `mob` the id of any mob the lab
registers (the bison without it; steps are checked against its clips), `what` says what the tester sees;
phrase questions so that yes means it looks right. `camera` is `side`
(default), `front`, `back` or `above`, seen from the animal, which stands on
the pad's centre facing east. `setup` is lab steps run in order:
`walk|trot|run [blocks]`, `start|play <action>`, `release`, `hurry [budget]`,
`cut`, `stand` (ends the move and cuts the action), `wait <ticks>` and
`wait <phase>` (gives up after 30 s). For [behaviour scenes](../docs/behaviour/working.md#reproduce-a-decision)
use `auto day|evening|night|tired|morning|idle|live`, `season spring|summer|autumn|winter` and `expect <action>|awake|calm`
(`calm`: no threat response runs), or
`behaves <behaviour>` for the routine's choice whether or not a clip plays. Stand-ins for threat scenes:
`threat <blocks>` puts a wolf, `neighbour <blocks>` a sheep, that far ahead
(1 to 24) facing the animal; `approach|retreat <blocks>` walks the wolf to
that distance (a wait); `hit` has it bite the animal; `remove` takes it away.
`stage` is pieces on a 25 by 25 pad of
flat grass, each with its parameters (blocks; left out, the default):

| Piece | Parameters (default, range) |
|---|---|
| `pool` | `size` 5 (1 to 21), `depth` 1 (1 to 2): water around the animal |
| `roof` | `height` 2 (1 to 8, in half blocks): the slabs' underside above the grass; `size` 5 (1 to 21) |
| `wall` | `distance` 4 (2 to 11) ahead, `length` 7 (1 to 21), `height` 2 (1 to 6) |
| `trees` | `count` 4 (1 to 4) placeholder oaks at the pad's corners |
| `oak` | One of these oaks, its trunk `distance` 1 (1 to 8) ahead: at 1 beside an animal that climbs |
| `slope` | `rise` 2 (1 to 6) over `length` 6 (2 to 9), from two blocks ahead |
| `browse`, `fruit`, `roots`, `insects`, `seeds`, `ledge`, `cover`, `burrow`, `den`, `roost` | `size` 5 (1 to 9), `distance` 0 (0 to 8) ahead: carpets on the grass that [stand for](../docs/behaviour/working.md#what-runs-today) this food or place; a `roost` lies on logs, one block up |

Loading is strict: an unknown field, piece, step or action, a value out of
range or broken JSON refuses the whole file.

### An agent's review round

`tools/lab.py` (standard library only; `--game <dir>` for another game
directory than `game/lab/run`):

| Command | Does |
|---|---|
| `python3 tools/lab.py scenes <file>` | Checks a scene file with the lab's rules and installs it; the running lab picks it up within a second and starts a new round (the tester is told). A refused file is not installed |
| `python3 tools/lab.py scenes --kind art\|behaviour --mob <id>` | Installs the lab's own scenes of that kind on that mob, saying which it leaves out. A swimmer or a flier gets routine scenes built from its plan instead of the ground routine's. A scene is about behaviour if its setup has an `auto` step |
| `python3 tools/lab.py run [<file>] [--kind ...] [--mob <id>] [--verbose]` | Runs scenes in the test server without the game's window (only the scenes, not the GameTest suite). Prints each scene's outcome and the decisions behind a failure; exit code 1 if one failed. Needs Java 25 |
| `python3 tools/lab.py scenes --default` | Removes it: the lab's own scenes again |
| `python3 tools/lab.py state` | What the review shows now, and a broken scene file's error |
| `python3 tools/lab.py notes` | The answers, notes and ships not seen yet (remembered in `lab-review/notes.seen`) |
| `python3 tools/lab.py notes --wait` | Waits up to 1.5 minutes for the next; prints `ARRIVED:` and them, or `NOTHING YET` with exit code 3: run it again |

Before a round, `run` the scenes: a tester only answers what a test cannot.
A round: write the scenes for what changed, `scenes <file>`, ask the tester
to start `./gradlew :lab:runClient` (or tell them the new round is in the
running game), then `notes --wait` in a loop, answering in the conversation
as notes come, until a `SHIPPED` line arrives. `state` shows where the tester
is. Without an installed file the lab's own scenes run; a scene file that
the lab refuses while running is reported on the panel and in `state.json`,
and the scenes stay as they were.

## Licence

`anim` and `kit` are under the [MIT License](LICENSE): a copy keeps the
notice. The lab and every mob's code and data are under the repository's
[MIT No Attribution](../LICENSE).
