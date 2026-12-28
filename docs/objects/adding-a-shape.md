# Adding a shape

Which files a new tree shape owns, what it may call, and the rules every tree
keeps.

Each new tree shape is built in its own files, so several shapes can be built at
once without touching a shared file. The dispatch (`Generator`, `ShapeParameters`,
`DefinitionReader`), the generated definition index and the `tree` slots in
`roles.json` already cover `broadleaf`, `rainforest`, `stilt`, `umbrella`,
`bottle` and `shrub`. A shape worker owns, and replaces the placeholder in:

| File | |
|---|---|
| `src/main/java/brutalvanilla/objects/<Shape>Parameters.java` | the record and its `read(Fields, JsonObject, String path)`; every field required unless marked, unknown fields are errors (`f.only`) |
| `src/main/java/brutalvanilla/objects/<Shape>Generator.java` | `static GeneratedObject generate(Definition, <Shape>Parameters, GenerationRequest, double age)`, plus any classes of its own named `<Shape>...` |
| `src/main/java/brutalvanilla/objects/<Shape>Proportions.java` | a `TreeProportions`: everything about the tree that is settled before the first block. The generator builds from it; it uses no `Geometry`, `Block` or other part of a built object (`TreeProportionsTest` checks that) |
| `src/main/resources/brutalvanilla/objects/definitions/<species>.json` | the species; it is bundled without further edits |
| `src/test/java/brutalvanilla/objects/<Shape>Test.java` | the shape's tests, including `Examples.checkReplayAges("aoa:<species>", seed)` |
| `examples/replay/<species>-0.25.json`, `-0.65.json`, `-1.0.json` | the committed replays that test writes with `-PupdateExamples` |

Everything else is shared: do not edit `Generator.java`, `ShapeParameters.java`,
`DefinitionReader.java`, `Definitions.java`, `roles.json`, `TreeGenerator.java`,
`Geometry.java`, `Growth.java`, `Rng.java`, `Curve.java`, `Fields.java`,
`examples/*.jsonl`, the other replays or `Generator.REVISION`. If a shape needs a
change there, name it in the report instead. Material slots are fixed; a
definition may still map one to a new role.

What a shape may call (package `brutalvanilla.objects`):

- `Geometry`: `add(x, y, z, role, orientation, branch, surface)` places a block and
  returns its index, or -1 when the position is taken (the first block placed
  wins); `occupied`, `block(index)`, `blocks()`, `attachments()` (every exposed face
  of a block with a surface), `measures()` (`height`, `width`), `frozen(measures)`,
  `key(x, y, z)`.
- `Rng.of(seed, name, keys...)` keyed streams with `nextDouble`, `range`, `chance`;
  `Curve.at`; `Growth.read` for a `growth` parameter of `[{age, height, radius}]`;
  `ConiferParameters.profile` for `[[h, factor], ...]`; `Fields` for reading JSON
  with paths.
- `Branch(id, parent, blocks)`, `TreeStructure(branches, foliage)`,
  `GeneratedObject(request, blocks, tree, attachments, null, measures)`;
  `TreeGenerator.TRUNK`, `TreeGenerator.STAND`, `TreeGenerator.TAU` and
  `TreeGenerator.angleBetween(a, b)`.

Every tree keeps these invariants:

- The same seed, definition and age give the same object. Every random choice
  draws from its own keyed `Rng` stream, never a shared sequence.
- Growing keeps the past: at a higher age the same seed keeps the trunk and every
  surviving branch with its ID and position. A branch that loses its space keeps
  its ID with no blocks.
- `StrictMath` for every transcendental function (`sin`, `cos`, `atan2`, `log`,
  `pow`, `hypot`), never `Math`.
- Blocks have integer coordinates, a role from the definition's slots
  (`definition.role(slot)`) and an orientation (log axis or `none`). y = 0 is the
  ground layer, the trunk at x = z = 0.
- `branches` (trunk first, every block in exactly one branch), `foliage` indices,
  attachment faces (give wood blocks the `surface` role) and `meta.measures`
  (`height`, `width` and any shape measure) are filled.
- The environment is read only through documented keys; others are
  `invalid_environment`.
- The stump, broken and fallen forms keep working: they read the standing tree's
  blocks and branches (`trunk` first, its upright blocks the trunk, the limbs
  with it as their parent) and use the `trunk`, `root`, `branch`, `surface`,
  `exposed`, `rotten` and `needles` or `leaves` slots, whatever the shape.
- The replay points are ages 0.25, 0.65 and 1.0.

Test with `./gradlew :objects:test` (from `game/`), or one shape with
`--tests '*BroadleafTest'`; write new replays with `-PupdateExamples` and check
that only your files changed. The fir and boulder replays must stay
byte-identical.
