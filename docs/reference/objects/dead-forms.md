# Stumps, broken and fallen trees

The other forms every tree shape has, and the `fallen` block that tunes them.
Code: `game/objects/src/main/java/brutalvanilla/objects/FormerTree.java`,
`BrokenTreeGenerator.java`, `FallenTreeGenerator.java`, `Condition.java`.

These forms are what is left of one tree. `FormerTree` grows the species' standing tree and takes it apart into its
trunk, roots and limbs; `BrokenTreeGenerator` and `FallenTreeGenerator` keep some of them, so every form follows its
species and changes with it. `stump` and `broken` need nothing in the definition, `fallen` its `fallen` block.

- **Age.** A request may give the age the tree had; below 0.25 it counts as 0.25. Without one the seed draws an age
  from 0.6 to 1, more often a high one (half of them above 0.86), because mostly old trees are felled, snap or fall.
  The seed is mixed with the species, so the same seed gives different remains for different species.
- **Stumps** are 1 to 4 blocks high, mostly 1 or 2 for a slim trunk, higher where stilts carry the trunk. They stand
  on the tree's own foot: a trunk with buttresses, stilts or a 2x2 base keeps it, and the few roots beside a slim
  trunk may be gone. A tree without roots leaves one column, with one or two root spurs on about a quarter of the
  stumps; a quarter of those from 0.85 on is wider than the trunk. A thick one ends slanted or jagged. Some have a
  small leafy shoot.
- **Broken trunks** keep the foot and 3 blocks up to 0.6 of the tree's height (0.35 once decayed), with one to three
  bare blocks at the break. A slim one may have a splinter beside the break (branch `splinter`), or the broken-off top
  still hangs from it (`top`). About a third have no stub; the others have some where the tree had limbs and some
  where it had none, more of them near the break. Decayed ones have no stubs.
- **Fallen trees** are a section of the trunk, from the ground or from higher up, with its thickness, rolled to any
  side. The length lies in `fallen.length` and within the trunk with the leading limb of a fork, so a short tree
  leaves less than the least. Some keep a root plate, some lie in two pieces offset by a block, and the stubs are what
  is left of the tree's limbs, so a conifer has short ones and an oak long ones. Nearly half of the logs that keep
  none of those get a few where the tree had no limb. A trunk with buttresses or a ring of roots keeps part of them
  along its thick end. A few fresh ones keep leaves near the crown.
- **Conditions.** Fresh wood is bare (`exposed`) only at its breaks; weathered wood has also lost bark elsewhere, has
  shorter stubs and no leaves, and a weathered stump may have a rotten heart; decayed wood is all `rotten`, without
  stubs, half the decayed stumps on a wide foot are hollow, and a decayed log has gaps.

Stumps and broken trunks reach no further than the standing tree, and fallen ones no further than half the longest
`fallen.length` plus one block from the origin. The origin lies in the trunk at y = 0, except under a trunk on stilts and
in the gap of a decayed log.
