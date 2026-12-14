# Game

The game side of BrutalVanilla, as source: what a mob needs to run in Minecraft
26.3 (Fabric Loader 0.20.1, Java 25, Mojang names). See the
[behaviour design](../docs/behaviour/design.md), sections 1, 6 and 11.

| Folder | What it is |
|---|---|
| `anim/` | The animation player: plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client. Plain Java, package `brutalvanilla.anim` |

## Build and test

Needs a JDK 25. Gradle comes from the wrapper here.

```sh
cd game
JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew test
```

Build output stays in the ignored `build/` folders.
