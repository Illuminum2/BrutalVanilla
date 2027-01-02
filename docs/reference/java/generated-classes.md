# Generated classes

What the generators write from a mob's committed files: model, animations and
play data as Java, and a whole species with its routine.
Code: `tools/bb2java.py`, `tools/lab_species.py`; both need only the Python
standard library (3.11 or newer). Generated files are never edited or committed.

## `bb2java.py`

```sh
python3 tools/bb2java.py mobs/bison/bison.bbmodel --package demo.client --out /tmp/gen/client \
        --play-package demo --play-out /tmp/gen/main
```

It writes `BisonModel.java` and `BisonAnimations.java` to `--out` and, because
`bison.play.json` lies beside the model, `BisonPlay.java` to `--play-out`.

| Option | Does |
|---|---|
| `<file>` | A `.bbmodel`, or a `.geo.json` with `--animations <file.animation.json>` |
| `--package`, `--out` | Package and folder of the generated classes; required |
| `--play-package`, `--play-out` | The same for the play class; default: `--package`, `--out` |
| `--name <Base>` | The class name instead of the file's |
| `--root <dir>` | What the recorded source path is relative to; default: the source's repository |
| `--skip-molang` | Leaves out keyframes with expressions instead of failing |
| `--check <dir>` | Regenerates every file below `<dir>` in memory; exit 1 if one is stale. The folder must lie inside the repository, where it finds the sources |

## The three classes

| Class | Side | Holds |
|---|---|---|
| `<Name>Model` | client | A constant per part (`BODY = "body"`), `TEXTURE_WIDTH`, `TEXTURE_HEIGHT`, `DRAW_ORDER` ([drawing order](kit.md#drawing-order)), `createBodyLayer()` |
| `<Name>Animations` | client | One `AnimationDefinition` per clip: `WALK`, `EAR_FLICK_RIGHT` |
| `<Name>Play` | both | `ID`, `FORMAT`, `SIZE`, `HIT`, a `PlayData.Clip` per clip, `CLIPS`, `RIG`, and a rig per planned mode such as `FLY_RIG` |

```java
public static final int FORMAT = 3;
public static final PlayData.Size SIZE = new PlayData.Size(2.6F, 1.8F, 1.0F);
```

`<Name>Play` comes from the [play-data file](../mob/play-json.md) and is checked
against the model. Its types are in [anim](anim.md#play-data). Bezier keys are
baked every 0.05 s. The generator warns where a channel mixes linear and
catmullrom keys, which the game joins slightly differently than Blockbench.

## `lab_species.py`

| Command | Writes |
|---|---|
| `python3 tools/lab_species.py <out>` | Every species whose plan a routine runs, for the lab: classes and textures |
| `python3 tools/lab_species.py --mod <package> <namespace> <out>` | The same for a mod of its own: `main/`, `client/`, `resources/` |
| `python3 tools/lab_species.py --fixtures <out> <mob>...` | Classes and textures of the named mobs, for tests |

It runs `bb2java`, [compiles the plan](../../tools/plan-compilers.md) and takes
the textures out of the model. What a mod does with the result is in
[`game/README.md`](../../../game/README.md#generated-classes); the lab's build runs
it as the Gradle task `generateSpecies`.
