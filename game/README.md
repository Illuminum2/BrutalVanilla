# Game

The game side of BrutalVanilla, as source: what a mob needs to run in Minecraft
26.3 (Fabric Loader 0.20.1, Java 25, Mojang names). See the
[behaviour design](../docs/behaviour/design.md), sections 1, 6 and 11.

| Folder | What it is |
|---|---|
| `anim/` | The animation player: plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client, and `PlayData`, the form the generator writes play data in. Plain Java, package `brutalvanilla.anim` |
| `kit/` | Fabric mod `brutalvanilla-kit`, the generic game side of an animated mob. Server: `MobAnimation` (a move and an action: start, play, release, hurry, cut; marks as events; the `with` rule) on `AnimatedMob`, which syncs the action, keeps one waiting, travels and saves a held action, and its `BodyShape` (below). Client: `AnimatedMobRenderer` and `AnimatedModel` over the generated classes, with head look, ear lock and blinking, and the hit shapes drawn as outlines when the mod turns them on. Carries `anim` in its jar |
| `lab/` | Dev-only Fabric mod `brutalvanilla-lab`: the bison on the kit, with no behaviour, driven by `/lab` (`walk`, `trot`, `run [blocks]`; `start`, `play <action>`; `release`; `hurry [budget]`; `cut`) on every bison within 32 blocks. It draws the hit shapes always; `/labhitboxes` (or `/labhitboxes false`) turns them off. `/lab review` asks a tester questions about what they see ([Review](#review)). Its GameTests test the kit |

## Build and test

Needs a JDK 25. Gradle comes from the wrapper here.

```sh
cd game
JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew test
```

| Command | Does |
|---|---|
| `./gradlew test` | JUnit: the player's timing (`anim`) and the bison's play data (`lab`) |
| `./gradlew :lab:runGameTest` | The kit's server GameTests on the bison |
| `./gradlew :lab:runClientGameTest` | Renders the bison grazing; the shot goes to `lab/build/run/clientGameTest/screenshots/` |
| `./gradlew :lab:runClient` | The game with the lab; make a world, `/summon brutalvanilla-lab:bison`, then `/lab ...` |

Build output stays in the ignored `build/` folders.

## Generated classes

`tools/bb2java.py` turns a mob's `<mob>.bbmodel` and `<mob>.play.json` into
three classes: the model geometry and the keyframes (client) and the play data
(both sides, a `PlayData.Clip` per clip, the rig as `RIG` and the play data
format as `FORMAT`). It needs only
Python 3. The lab runs it at build time (`generateBison`) and writes the
textures embedded in the `.bbmodel` as PNGs (`extractBisonTextures`); nothing
generated is committed. What the generated classes need at run time: `anim`
(`AnimRig`, `PlayData`) and Minecraft's own animation and model classes.

## Body shape

A mob's size is the card's `size` (standing, in blocks), which reaches the
game through the play data as `<Mob>Play.SIZE`; no size is typed in Java.
`BodyShape.of(SIZE, CLIPS)` derives what the game uses, the same for every mob:

- **One collision box**, square: side `max(width, 0.5)`, height
  `max(height, 0.5)`. The minimum keeps small and thin mobs hittable (a
  standing eagle gets a slightly generous box rather than an exact one).
- **At most two hit parts**, hit-only copies of the box moved forward and back
  along the body's facing, so at most three boxes in all. A mob gets them when
  its length overhangs the box by at least 0.5 at each end (`(length -
  side) / 2 >= 0.5`), and they sit that overhang away from the centre. Parts
  never trace the body; they only reach the head and the tail. The bison (2.6
  x 1.8 x 1.0) gets a 1.0 box and parts 0.8 ahead and behind.
- **A lower box while an action holds**: an action with `height` in `[play]`
  (the bison's sleep 1.4, wallow 1.2) lowers the box when its hold starts and
  raises it when the action leaves the hold (a release, a hurry or a cut), as
  soon as the standing box is free of blocks; until then it stays low and
  tries again each tick.

Setting up a mob: keep `public static final BodyShape SHAPE =
BodyShape.of(<Mob>Play.SIZE, <Mob>Play.CLIPS)`, size the entity type with
`.sized(SHAPE.side(), SHAPE.height())`, and pass `SHAPE` as the last argument
of the `AnimatedMob` constructor. The parts are hit by the crosshair, arrows
and other projectiles and the spear's reach through one mixin on
`ProjectileUtil`; nothing else (collision, suffocation, pushing) sees them.

## Review

The lab asks a tester in the game explicit questions and keeps the answers in
a file an agent can read. Chat and commands only; all of it runs on the server.

| Command | Does |
|---|---|
| `/lab review [topic]` | Starts a round on the nearest bison within 32 blocks (all questions, or one topic such as `hitbox` or `animation`). Each question's setup runs first, then the question shows in chat with clickable answers (yes, no, skip) and an *add a note* button; an answer moves to the next question; the end says how many were answered and where the file is. One round per player; a new one ends the old |
| `/lab review stop` | Ends your round |
| `/lab answer <question> <answer> [note...]` | Records an answer (what the buttons run; a script or the server console can run it too). Without a round it goes to the nearest bison |
| `/lab note <text...>` | Adds a note alone to the question you answered last |
| `/lab feedback` | Sums up the file: records per answer, the latest "no" answers with their notes, and the path |

For the hit shapes: `/summon brutalvanilla-lab:bison`, stand next to it,
`/lab review hitbox`, then click an answer under each question.

**The file** is `lab-feedback/<mob>.jsonl` in the game directory
(`lab/run/lab-feedback/bison.jsonl` under `runClient`; the GameTests write to
`lab/build/run/gameTest/`). One JSON object per line, only ever appended:

| Field | Holds |
|---|---|
| `question`, `topic`, `text` | The question's id, its topic and its text as asked |
| `answer` | One of its answers, `skip`, or `note` for a note added alone (to the question named) |
| `note` | The tester's note, or null |
| `time`, `player` | When (UTC, ISO 8601) and who answered |
| `state` | The bison at that moment: `action` (or null), `phase` (`none`, `in`, `hold`, `out`, `hurried`), `gait` (the lab's move under way, `stand` with none), `boxHeight` (blocks), `hitParts` (whether it has end boxes), `playFormat`, `labVersion` |

```json
{"question":"hitbox.sleep","topic":"hitbox","text":"The bison is lying asleep now. ...","answer":"no","note":"the box stays too high","time":"2026-12-14T09:30:04.873Z","player":"Dev","state":{"action":"sleep","phase":"hold","gait":"stand","boxHeight":1.4,"hitParts":true,"playFormat":3,"labVersion":"0.1.0"}}
```

**Adding a question**: add an object to
`lab/src/main/resources/brutalvanilla/lab/questions.json` with `id` (one word,
such as `hitbox.sleep`), `topic`, `text` (plain words for a tester who has
never read the code; phrase it so that "yes" means it looks right), and
optionally `setup` and `answers` (default `["yes", "no"]`; `skip` is always
offered). `setup` is a list of lab steps run on the bison in order:
`walk|trot|run [blocks]`, `start|play <action>`, `release`, `hurry [budget]`,
`cut`, `stand` (ends the move and cuts the action), `wait <ticks>` and
`wait <phase>` (gives up after 30 s and asks anyway). Start a setup with
`stand` so the question does not depend on the one before. An unknown field,
step or action, or a broken file, stops the game at load with the reason.

## Licence

`anim` and `kit` are under the [MIT License](LICENSE): a copy keeps the
notice. The lab and every mob's code and data are under the repository's
[MIT No Attribution](../LICENSE).
