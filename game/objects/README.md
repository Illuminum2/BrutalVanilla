# objects — procedural object library

Plain Java (package `brutalvanilla.objects`, Java 25, Gson only), no Minecraft or
Fabric. It turns a species definition, a seed and an age into blocks with abstract
roles, a branch structure and attachment candidates. The game
maps roles to blocks and places the result; the review tools talk to the same code
through a JSON process. Nothing here places anything in a world.

- `Definitions` loads definitions (`bundled()`, or `load(dir)`); `Generator` turns a
  `GenerationRequest` into a `GeneratedObject`. Errors are `ObjectException`s with
  a code and a path.
- `Generator.proportions(request)` gives a standing tree's `TreeProportions` without
  building it: its height, the base of its crown, the clumps of leaves that make up
  the crown, and the exact columns its wood stands on. Each shape's
  `<Shape>Proportions` works them out, and its generator builds the tree from the
  same figures. It is empty for what only the built object tells: the fallen, stump
  and broken forms, and boulders.
- Shapes: `TreeGenerator` (tree / conifer, standing; `KrummholzGenerator` in a
  wind-beaten stand), `BroadleafGenerator` (tree /
  broadleaf, standing), `RainforestGenerator` (tree / rainforest, standing),
  `UmbrellaGenerator` (tree / umbrella, standing), `BottleGenerator` (tree / bottle,
  standing), `StiltGenerator` (tree / stilt, standing), `ShrubGenerator` (tree / shrub,
  standing), `BrokenTreeGenerator`
  (the stump and the broken trunk of every tree but a shrub), `FallenTreeGenerator` (the fallen form of a tree with a `fallen`
  block), `BoulderGenerator` (boulder / rounded), `FieldstoneGenerator` (boulder /
  fieldstone).
- `review/` is the only JSON boundary: `ReviewJson` (request and object encoding)
  and `ReviewProcess` (the NDJSON process).
- Resources in `src/main/resources/brutalvanilla/objects/`: `roles.json` (the slots
  of each family and their default roles), `definitions/` (one file per
  species). The build generates `definitions/index.json`, the list of
  the folder's files that `bundled()` reads from the classpath (also inside a jar).

## Determinism

Keyed random streams, `StrictMath`, 64-bit seeds as strings: [Determinism](../../docs/reference/objects/determinism.md).

## The process

Starting the jar, request and response lines, every field of a generated object, error codes: [The request process](../../docs/reference/objects/protocol.md#the-process).

## Definitions

The fields every species file shares, and the material slots: [The definition format](../../docs/reference/objects/definition-format.md#definitions).

### Stumps, broken and fallen trees

The `fallen` block and the forms `stump`, `broken`, `fallen`: [Stumps, broken and fallen trees](../../docs/reference/objects/dead-forms.md).

### tree / conifer

Firs, spruces, larch: [tree / conifer](../../docs/reference/objects/conifer.md).

#### Krummholz

The wind-beaten dwarf form of a conifer at the tree line: [tree / conifer](../../docs/reference/objects/conifer.md#krummholz).

### tree / rainforest

Kapok, cacao: buttresses, a high crown: [tree / rainforest](../../docs/reference/objects/rainforest.md).

### tree / umbrella

Acacia: forked limbs under flat discs: [tree / umbrella](../../docs/reference/objects/umbrella.md).

### tree / bottle

Baobab: a thick trunk with leaf tufts: [tree / bottle](../../docs/reference/objects/bottle.md).

### tree / stilt

Mangroves on prop roots: [tree / stilt](../../docs/reference/objects/stilt.md).

### tree / broadleaf

Oaks, birch, aspen, poplar, magnolia: [tree / broadleaf](../../docs/reference/objects/broadleaf.md).

### tree / shrub

Gambel oak thickets use the [shrub generator](../../docs/reference/objects/shrub.md).

### boulder / rounded

A single rounded mass with a vein and inclusions: [Boulders](../../docs/reference/objects/boulders.md#boulder--rounded).

### boulder / fieldstone

Small stones of 1 to about 6 blocks, partly sunk: [Boulders](../../docs/reference/objects/boulders.md#boulder--fieldstone).

## Adding a shape

Files a shape owns, calls it may use, invariants, tests: [Adding a shape](../../docs/objects/adding-a-shape.md).

## Reviewing tree shape

Reference seed, three ages, turning the tree, seed sweeps, stands: [Reviewing tree shape](../../docs/objects/reviewing-tree-shape.md).

## Tested examples

`./gradlew :objects:test`. `examples/` holds the inputs and committed
outputs; `./gradlew :objects:test -PupdateExamples` rewrites the outputs (review
the diff).

| File | |
|---|---|
| `replay.jsonl` → `replay/*.json` | four replay cases: fir 482917362 at 0.25 (6 high, 3 wide, 18 blocks), 0.65 (13 × 7, 129 blocks), 1.0 (16 × 7, 160 blocks); mixed boulder 9007199254740993 (5 × 3, 30 blocks) |
| `batch.jsonl` → `batch.responses.jsonl` | three ages in one batch; a sheltered stand, a fallen log, a decayed one; an inline definition |
| `digests.txt` | a digest of the whole objects of every bundled definition, per stand (with `wind_beaten` where offered) and form, over eight seeds and the ages around every step of 0.05; a change that must not alter any object leaves it as it is |
| `errors.jsonl` → `errors.responses.jsonl` | one error per request field, a bad inline definition, a missing field, a non-string id and a truncated line |

The tests also check: the trunk kept and every bough kept on its tier across
ages, for nine seeds including the extremes; stands shed only below the skirt;
every bough face-connected to the trunk through its own blocks; role resolution
and invalid parameters with their paths; fallen lengths 4–10 and conditions near
25/50/25 over 4000 seeds; stumps no wider than the tree's own foot, or three
blocks more on a slim trunk; a fifth to a half of the fresh broken
trunks without a stub; 2^53 + 1 exact and distinct from 2^53; and a real
process round trip with malformed lines between good ones.
