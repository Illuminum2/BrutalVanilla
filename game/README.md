# Game

The game side of BrutalVanilla, as source: what a mob needs to run in Minecraft
26.3 (Fabric Loader 0.20.1, Java 25, Mojang names). See the
[behaviour design](../docs/behaviour/design.md), sections 1, 6 and 11.

| Folder | What it is |
|---|---|
| `anim/` | The animation player: plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client, and `PlayData`, the form the generator writes play data in. Plain Java, package `brutalvanilla.anim` |
| `kit/` | Fabric mod `brutalvanilla-kit`, the generic game side of an animated mob. Server: `MobAnimation` (a move and an action: start, play, release, hurry, cut; marks as events; the `with` rule) on `AnimatedMob`, which syncs the action, keeps one waiting, travels and saves a held action, and its `BodyShape` (below). Client: `AnimatedMobRenderer` and `AnimatedModel` over the generated classes, with head look, ear lock and blinking, and the hit shapes drawn as outlines when the mod turns them on. Carries `anim` in its jar |
| `lab/` | Dev-only Fabric mod `brutalvanilla-lab`: the bison on the kit, with no behaviour, driven by `/lab` (`walk`, `trot`, `run [blocks]`; `start`, `play <action>`; `release`; `hurry [budget]`; `cut`) on every bison within 32 blocks. It draws the hit shapes always; `/labhitboxes` (or `/labhitboxes false`) turns them off. Its GameTests test the kit |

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

## Licence

`anim` and `kit` are under the [MIT License](LICENSE): a copy keeps the
notice. The lab and every mob's code and data are under the repository's
[MIT No Attribution](../LICENSE).
