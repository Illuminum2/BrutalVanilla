# Game

The game side of BrutalVanilla, as source: what a mob needs to run in Minecraft
26.3 (Fabric Loader 0.20.1, Java 25, Mojang names). See the
[behaviour design](../docs/behaviour/design.md), sections 1, 6 and 11.

| Folder | What it is |
|---|---|
| `anim/` | The animation player: plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client, and `PlayData`, the form the generator writes play data in. Plain Java, package `brutalvanilla.anim` |
| `kit/` | Fabric mod `brutalvanilla-kit`, the generic game side of an animated mob. Server: `MobAnimation` (a move and an action: start, play, release, hurry, cut; marks as events; the `with` rule) on `AnimatedMob`, which syncs the action, keeps one waiting, travels and saves a held action. Client: `AnimatedMobRenderer` and `AnimatedModel` over the generated classes, with head look, ear lock and blinking. Carries `anim` in its jar |
| `lab/` | Dev-only Fabric mod `brutalvanilla-lab`: the bison on the kit, with no behaviour, driven by `/lab` (`walk`, `trot`, `run [blocks]`; `start`, `play <action>`; `release`; `hurry [budget]`; `cut`) on every bison within 32 blocks. Its GameTests test the kit |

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
(both sides, a `PlayData.Clip` per clip and the rig as `RIG`). It needs only
Python 3. The lab runs it at build time (`generateBison`) and writes the
textures embedded in the `.bbmodel` as PNGs (`extractBisonTextures`); nothing
generated is committed. What the generated classes need at run time: `anim`
(`AnimRig`, `PlayData`) and Minecraft's own animation and model classes.

## Licence

`anim` and `kit` are under the [MIT License](LICENSE): a copy keeps the
notice. The lab and every mob's code and data are under the repository's
[MIT No Attribution](../LICENSE).
