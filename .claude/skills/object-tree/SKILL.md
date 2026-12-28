---
name: object-tree
description: Add or change a tree species or tree shape in the procedural object library (game/objects) - pick the real species, set its crown envelope, build it in the shape's Java and definition JSON, review it in a collage of ages and seeds, turn the agreed rules into tests, and show the owner. Use when asked for a new tree species, a new tree shape, or changes to how a tree looks. Not for mobs or items.
---

# Object tree

A tree is a shape (Java) plus one definition per species (JSON) in
[the object library](../../../game/objects/README.md). What a good tree
is and the owner's rules are in
[building a tree](../../../docs/objects/trees.md); the collage, what to
look at and the tests in [checking trees](../../../docs/objects/checking-trees.md).
Read both before building. The definition's fields are in
[the definition format](../../../docs/reference/objects/definition-format.md)
plus one page per shape beside it; a species' own notes are in
[per shape](../../../docs/objects/per-shape.md).

## Files you own

- A new species of an existing shape: `definitions/<species>.json`, its
  replays `examples/replay/<species>-*.json` and its cases in
  `<Shape>Test.java`.
- A new or reworked shape: also `<Shape>Parameters.java`,
  `<Shape>Generator.java` and helper classes named `<Shape>...`.

Every other file is shared
([adding a shape](../../../docs/objects/adding-a-shape.md)). If you
need one changed, work around it and name the change in your report.

## 1. The species

Name the real species and use its common name as the id (`aoa:kapok`,
not `aoa:jungle_tree`). Write down, before any code: what identifies it at
a distance, its crown envelope from the side and from above (dome, disc,
spindle, cone, tufts), its height and width at ages 0.25, 0.65 and 1.0
against vanilla's counterpart, and where a player walks between trees.

## 2. Data first

If a shape for it exists, try the species as data only. If it cannot be
done in data, the shape lacks a parameter: add that parameter, keep the
other species' replays unchanged, and say so.

## 3. Build

Envelope first, then trunk and limbs inside it, then foliage masses, then
age and seed variation ([build order](../../../docs/objects/trees.md#build-order)).
Keep the library's invariants
([determinism](../../../docs/reference/objects/determinism.md)): keyed `Rng`
streams, `StrictMath`, the younger tree kept in the older one.

## 4. The loop

Build the review jar after a Java change, render the collage, look at it,
write down honestly what is wrong, make one change of construction, and
repeat ([the loop](../../../docs/objects/checking-trees.md#the-loop)).
Look at about six images per species at most. Fix what the owner named
and keep what they liked; do not overcorrect.

## 5. Tests

Add the measurable rules the species relies on to `<Shape>Test.java`
over many seeds ([measurable checks](../../../docs/objects/checking-trees.md#measurable-checks)),
write the replays with `-PupdateExamples`, check that only your files
changed, and run `./gradlew :objects:test` from `game/`.

## 6. Show the owner

Stop when the collage looks presentable to you, or earlier when a remark
of the owner's conflicts with the real species or a fix needs a shared
file. Report: the collage path, heights and widths at the three replay
ages, the parameters a species can set, your own criticism of what still
looks wrong, requests for shared files and the test result. Your opinion
of the collage is not the owner's approval.
