# Checking a tree

Two things answer whether a tree is right: the collage, which you and the
owner look at, and the shape's tests, which hold every rule that can be
measured over many seeds. What a good tree is, is in
[building a tree](trees.md). Looking closer, in the viewer, at single
seeds and stands: [reviewing tree shape](../../game/objects/README.md#reviewing-tree-shape).

## The collage

**Owner:** "show me a collage per tree for example from young to old
2-3x to get a feel for it."

```sh
cd game && ./gradlew :objects:reviewJar && cd ..     # after a Java change
python tools/objects_collage.py aoa:<species> --out <temp folder>/<species>-<round>.png
```

It shows five ages (0.25 to 1.0) across and three seeds down at one
scale, each cell a side view with the crown seen from above under it, a
2-block player and a ruler for scale. A changed definition shows without
a rebuild; a Java change needs the jar rebuilt. Write the PNG outside the
repository under a name of its own: other agents may be writing
collages and logs at the same time. `--stand sheltered_stand` shows the
sheltered form, `--form fallen`, `stump` or `broken` the dead forms.

## What to look at

Look at the PNG yourself, at most about six times per species (each image
stays in your context), and say honestly what is wrong before changing
anything. In this order:

1. **Without the label:** does each cell read as the species?
2. **The top views:** one connected piece, few holes, near-round where
   the species is round, no wood showing.
3. **The side proportion:** crown thickness against width, clear height
   under the crown. A right top view on a short trunk can still read as a
   mushroom or a table.
4. **The masses:** few full masses, no pads thinner than about 3 wide and
   2 deep, no leaf strings, no leaf column hanging to the ground, no
   floating tier.
5. **The ages along a row:** the young tree a compact ball, the old one
   with character but not wild; the trunk and limbs of the younger tree
   still there in the older one.
6. **The seeds down a column:** the individuals differ in lean, height,
   fork and offset; the silhouette stays the species'.
7. **Wood:** trunk 1×1 unless old and giant, a root collar around a
   buttressed stem with fins as thick as the trunk calls for, stilt roots
   apart.

## The loop

- **One change of construction per round.** Look at the collage after
  each, before the next.
- **Do not overcorrect.** **Owner:** "The current versions do look cool
  so I don't want any fixes to overcorrect." Fix what the owner named and
  keep what they liked; do not stack fixes on a look that already
  worked.
- **Turn each agreed visual rule into a test** where it can be measured,
  over many seeds, so it holds without looking again.
- **Stop and show the owner** when the collage looks presentable to you,
  when the owner's remark and the species' real form disagree, or when a
  fix needs a shared file ([adding a shape](../../game/objects/README.md#adding-a-shape)).

## Measurable checks

Rules worth a test in `<Shape>Test.java`, run over many seeds and the
replay ages (the umbrella, stilt and rainforest tests have examples):

| Check | Catches |
|---|---|
| Foliage seen from above is one 4-connected piece | Separate plates, clover crowns |
| Holes in the top view stay under a limit | A ragged crown |
| Top-view bounding box near 1:1 for round species | Long or lopsided crowns |
| No wood is the highest block of any column | Logs on top |
| Every foliage block within a couple of blocks of wood; wood is one face-connected piece | Floating leaves, floating tiers |
| No foliage column reaching down to the ground | Hanging curtains |
| Block counts and height and width per age within a range | Too much or too little leaf mass, growth that shrinks |
| Stilt roots share no face | A fused pedestal |
| Root blocks on every side of a buttressed stem; fin width at the trunk at least the trunk's | Bare fins, thin fins on a 2×2 trunk |
| Crown depth to width and clear height under the crown within a range | Mushrooms and tables |
| A trunk and every surviving limb kept across ages, same seed | Growth that rebuilds the tree |
| Thick trunks only from their age and only for a share of seeds | 2×2 trunks everywhere |

Run them with `./gradlew :objects:test` from `game/`, one shape with
`--tests '*<Shape>Test'`.
