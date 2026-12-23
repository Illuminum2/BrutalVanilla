# The generator's structure

Which class does what in the object library, from a request to the finished
blocks. To add a shape: [adding a shape](../../objects/adding-a-shape.md).
Code: `game/objects/src/main/java/brutalvanilla/objects/`; how to build and
test it: [its README](../../../game/objects/README.md).

```text
definition JSON -> DefinitionReader (Fields) -> Definition(<Shape>Parameters)
GenerationRequest(definition, seed, age, stand, form, condition)
  -> Generator -> <Shape>Proportions -> <Shape>Generator -> Geometry
  -> GeneratedObject(blocks, branches, foliage, attachments, meta)
```

## Entry points

| Class | Does |
|---|---|
| `Definitions` | Loads species: `bundled()` from the jar, `load(dir)` from a folder |
| `Generator` | `generate` of a `GenerationRequest`; `proportions` of a standing tree without building it; `REVISION`, raised by any change to an output |
| `GeneratedObject` | Blocks, branches, foliage, attachments and metadata, before anything is placed |
| `ObjectException` | Every refusal, with a code and the path of the field |
| `review/ReviewProcess`, `review/ReviewJson` | The [JSON process](protocol.md), the only JSON boundary of the output |

## A class per shape

Each shape has `<Shape>Parameters` (its JSON fields, read and checked),
`<Shape>Proportions` (one seed's figures at one age) and `<Shape>Generator`
(the blocks).

| `family` / `shape` | Classes | Fields |
|---|---|---|
| `tree` / `conifer` | `Conifer*`; the generator is `TreeGenerator`; `Krummholz*` in a wind-beaten stand | [conifer](conifer.md) |
| `tree` / `broadleaf` | `Broadleaf*`, crown in `BroadleafCrown` | [broadleaf](broadleaf.md) |
| `tree` / `rainforest` | `Rainforest*` | [rainforest](rainforest.md) |
| `tree` / `umbrella` | `Umbrella*` | [umbrella](umbrella.md) |
| `tree` / `bottle` | `Bottle*` | [bottle](bottle.md) |
| `tree` / `stilt` | `Stilt*` | [stilt](stilt.md) |
| `tree` / `shrub` | `ShrubGenerator`, `ShrubParameters`: a placeholder | **Not built** |
| `boulder` / `rounded`, `fieldstone` | `BoulderGenerator`, `FieldstoneGenerator` | [boulders](boulders.md) |

The dead forms work on every tree shape: `FormerTree` takes a standing tree
apart, `BrokenTreeGenerator` builds the stump and the broken trunk,
`FallenTreeGenerator` the fallen tree ([dead forms](dead-forms.md)).

## Shared parts

| Class | Is |
|---|---|
| `Rng` | The keyed random streams ([determinism](determinism.md)) |
| `Growth`, `Curve`, `Range`, `IntRange` | The number forms of a definition |
| `Geometry`, `PositionSet` | The blocks while they are being built |
| `TreeStructure`, `Branch` | Which block belongs to which branch |
| `Roles`, `Block`, `Orientation`, `Face`, `Attachment` | Material slots and what a block says of itself |
| `Form`, `Condition` | `standing`, `fallen`, `stump`, `broken`; `fresh`, `weathered`, `decayed` |
