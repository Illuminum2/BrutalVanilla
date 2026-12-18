# Building a tree

A tree in the [object library](../../game/objects/README.md) is a shape
(Java: `<Shape>Generator`, `<Shape>Parameters`) and one definition per
species (`definitions/<species>.json`). The shape decides how a tree of
its kind is built; the definition gives one species' numbers. The files
a shape owns, the invariants every tree keeps and the helper API are in
[adding a shape](../../game/objects/README.md#adding-a-shape); this page
is about what makes the result a good tree. How to look at it and what to
test is in [checking trees](checking-trees.md).

Rules marked **owner** are the owner's, with their words quoted; change
them only with the owner. The rest is guidance: tree knowledge and what
the review rounds of the first species showed.

## What a good tree is

The pack is Vanilla+: a tree must still feel like Minecraft, only more
like the real species.

- **It reads as the species** at block scale, from the collage, without
  the label.
- **It has real structure:** a trunk, limbs as connected logs, foliage
  carried by them. No floating leaf balls, no leaf further than a couple
  of blocks from wood.
- **Few clear masses beat many small ones.** Air gaps and asymmetry keep
  it from reading as a blob; scattered single blocks read as noise.
- **It stays walkable.** Vanilla's counterpart is the lower bound for its
  size; trunks are 1×1 unless the species demands more (below), so paths
  between trees stay open.
- **Age** runs from 0 to 1: 0.25 a young tree, 0.65 mature, 1.0 old with
  character. The same seed keeps the younger tree's trunk and surviving
  limbs in the older one.

**Owner:** "You know more about trees than I do, so apply your knowledge
as well." Know the species' real form before building, and say where you
interpolate.

## Naming: pick the species first

**Owner:** "'jungle tree' isn't a real tree. Use your own knowledge to
find an appropriate name... then we can use actual real life
inspiration."

- A species id is the plain common name of a real species:
  `aoa:kapok`, `aoa:cacao`, `aoa:balsam_fir`. Not a biome word ("jungle
  tree") and not a role ("understory").
- Invented names only for a tree that is fictional on purpose.
- Choose the species before building, then build from references of
  that species. A different-looking kind of the same tree (a tall,
  leafy mangrove next to the low one) is a separate species with its own
  id.

## Build order

1. **The crown envelope first.** Decide one silhouette per species, from
   the side and from above: dome, disc, spindle, cone or tufts. Then hang
   limbs inside it and fill it with foliage. Building limb first and
   attaching a leaf pad to each limb gave separate plates, clover shapes
   from above and floating tiers.
2. **The trunk and limbs** inside the envelope, from the trunk outwards.
3. **Foliage masses** filling the envelope around the limbs.
4. **Age and seed variation** last (below).

## Rules

### Crown and foliage

- **From above, a crown is one connected piece** with few holes, close
  to round where the species is round. No wood shows from straight above
  on a living tree.
- **Masses, not strings.** A leaf pad is at least about 3 wide and 2
  deep. No 1-block-wide leaf strings ("worms"), no leaf column hanging
  down to the ground.
- **Young trees are compact rounded balls** of three or more layers, not
  flat plates.
- **Old trees get character, not chaos:** a broader or more broken crown,
  lost lower limbs, at most one dead limb, below the crown.
- **Break regular tiers** with jitter and gaps. Evenly repeating tiers
  read as a totem pole.

### Trunk, roots and limbs

- **Trunks are 1×1.** A 2×2 trunk only for the oldest individuals of a
  giant species, and only for a share of seeds.
- **A buttressed base is a root collar first:** root blocks on every
  side of the stem, highest at the stem. Fins grow out of that collar and
  thin out only further away. A fin rises against the trunk, at least 2
  high where it meets it; a flat fin reads as a dropped log.
- **Fins scale with the trunk.** A 2×2 trunk never gets 1-wide fins where
  they meet it.
- **Stilt roots stay apart,** with no blocks touching, or they fuse into
  a pedestal.
- **Branches are logs only where the real tree has stem-like limbs.**
  Twig-thin branches are not built.
- **Big spreading species show their main limbs** below the leaf mass
  (acacia, kapok).
- **Mind the side proportion,** not only the top view: crown thickness
  against width, and the clear height under the crown. A round disc on a
  short trunk reads as a mushroom or a table.

### Variation

- **Seeds vary the individual** (lean, fork height, crown offset, limb
  count), never the species' silhouette.
- **A second species of a shape is data only.** If it needs Java, the
  shape lacks a parameter: add it (the swamp oak needed one for the
  crown's position).

## Per shape

| Shape | Species | Notes |
|---|---|---|
| `conifer` | fir, spruce, white spruce, balsam fir, black spruce | Needle fans on tiers, no branch logs. A narrow spindle (black spruce) still needs irregular tiers |
| `rainforest` | kapok, cacao | Kapok: tall bole, emergent crown with its main limbs showing below it, a root collar with fins, rare 2×2. Cacao: low, spreading understory tree |
| `umbrella` | acacia | A flat-topped, near-round disc on visible limbs |
| `stilt` | mangrove | A crown on a trunk raised on separate arched roots |
| `broadleaf` | oak, birch, tall birch, poplar | A continuous dome (oak) or narrow crown (birch, poplar) on stem-like limbs; no logs on top |
| `shrub` | | Not built |

What the owner said per species, in their words:

- **Conifers:** "I think we shouldn't add literal branches for stuff like
  firs as they are way too thin to represent in mc. For other trees where
  it's more like the stem it makes more sense." Fir: "the needles of the
  fir just seem to be going down quite far." A black spruce with regular
  stacked tiers: "it doesn't look like a tree. The old one fit better."
- **Oak:** "can of course have separate 'platforms', but probably a bit
  less intensely in most cases, and potentially with more height than
  planar differences... mostly affecting the first row, maybe the
  second." Then: "the canopy oak forms is still not continuous enough.
  It also now exposes logs on the top which is quite odd. Oldest of row
  one is also kinda still just too wild."
- **Acacia:** "doesn't really form the expected continuous canopy...
  kinda flat on top of some of the leaves." With a photo of an umbrella
  thorn: "It should have a much more continuous canopy, although the
  branches should still be kept. It should also be closer to round from
  the top."
- **Kapok:** "roots should also be there for age 0.65. Furthermore I
  believe that the stems should get bigger than 1x1 for the old
  versions." Then: "older trees bases/roots could still be a bit
  larger/more pronounced. For the thick stem, I don't think it should be
  that common and probably reserved only to the oldest trees." It "also
  shouldn't be our only jungle tree as the ground would be too open
  then". Vines are not part of a tree definition yet. With photos of
  real kapoks, on fins without a collar: "the roots are substantial in
  the wrong way now. they are just fins, no real root block that connects
  to the other roots at least directly around the tree. they can be a bit
  'fin-ny' further away... The 2x2 tree also still has 1 block wide fins.
  Just looks odd. The previous ones were better for sure." And: "for a
  kapok tree specifically I think the branches could be a bit lower to
  show them better. Slightly like what acacia is supposed to be."
- **Cacao:** "kinda lacking a few leaves... visually showing logs at the
  top are fine (under some circumstances, mostly never totally at the
  top) if they are branches, but then the leaves shouldn't be spread so
  weirdly, some ... almost has worms of leaves."
- **Mangrove:** "the leaves are generally hanging down too much, when the
  real tree appears to have them more upright than drooping... The total
  leave mass on a single mangrove also appears to be smaller in general,
  and if there is more it's often spread out smaller blobs." The taller
  kind with more leaf volume is a separate species.
