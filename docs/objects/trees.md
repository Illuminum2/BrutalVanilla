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
| `conifer` | fir, spruce, white spruce, balsam fir, black spruce, larch, Siberian larch, Sitka spruce, western hemlock, Douglas-fir | Needle fans on tiers, no branch logs; only the long limbs of the two giants, Sitka spruce and Douglas-fir, are wood inside, never bare from above. A narrow spindle (black spruce) still needs irregular tiers. Larch (Larix): a slender cone of short, tapering boughs, a few to every layer, with longer ones and gaps every two or three layers; airier than spruce and fir, but the trunk does not show within the crown and no tier reads as a plate; many old ones have lost their top. Siberian larch: a light, irregular crown under a strong upright leader; boughs of uneven length at uneven heights, never bare trunk rings at regular intervals. Sitka spruce: a dense dominant spire, broadest at its low arms; a few old ones keep heavy arms far up. Western hemlock: a full, uneven crown of long sprays that hang apart, and a bent tip of varying length; it must differ from the spruce in plain black outline. Douglas-fir: a tall bare bole under a flat, broken crown of separate rising limbs; young, an open cone; its boughs merge in places, since evenly spaced shelves read as a stack of plates. Conifers of a few blocks need a shape of their own, or they are all the same box with a skirt. Flat fans on every tier make all conifers the same stack: the slope of the boughs (`boughs.slope`) and the crown's outline set species apart. Krummholz is no species but a habit: fir, spruce and Sitka spruce grow as a small tree bent over to the east, its stem bare at the root and its needles in the lee, when the request's stand is `wind_beaten` ([README](../../game/objects/README.md#krummholz)); how often it stands where is the pack's choice |
| `rainforest` | kapok, cacao | Kapok: tall bole, emergent crown with its main limbs showing below it, a root collar with fins, rare 2×2. Cacao: low, spreading understory tree |
| `umbrella` | acacia | A near-round disc, one layer at the rim and two inside, with one smaller, off-centre, uneven third layer when broad, on a visible fan of limbs that fork low; taller than a table, underside stepping down towards the fork |
| `bottle` | baobab | A barrel of a trunk, five to six blocks across, that ends abruptly in a few thick limbs; a wide, flat crown of separate tufts with gaps between them, each at least three blocks wide. Young: a slim stem with one tuft |
| `stilt` | mangrove, mangrove apple | Mangrove (Rhizophora): upright leaf tufts on a trunk raised on arched roots no wider than the crown. Mangrove apple (Sonneratia): tall, full rounded crown on a compact root flare |
| `broadleaf` | white oak, English oak, swamp oak, silver birch, aspen, poplar, southern magnolia, Japanese mountain cherry, Darwin woollybutt | A continuous dome (oaks; the swamp oak's low and broad, on a swollen base), narrow crown (birch, aspen, poplar) or dense broad cone (magnolia) on stem-like limbs; no logs on top. An open crown of separate tufts over visible forks: low and spreading (mountain cherry) or on a long bare trunk (woollybutt: steep diagonal limbs, tufts at different heights with sky between, no flat platforms; bark rough and brown below, smooth and pale above, as on the real tree) |
| `shrub` | Gambel oak | Several short stems of uneven height on their own feet, each with its own mass of leaves, the low ones near the ground; a level underside on bare posts reads as a table. The stems' feet show, but in places the leaves reach the ground. No trunk, so no stump or broken form |

What the owner said per species, in their words:

- **Conifers:** "I think we shouldn't add literal branches for stuff like
  firs as they are way too thin to represent in mc. For other trees where
  it's more like the stem it makes more sense." Fir: "the needles of the
  fir just seem to be going down quite far." A black spruce with regular
  stacked tiers: "it doesn't look like a tree. The old one fit better."
- **Poplar:** "Poplar is also not smooth enough around." It is a closed,
  slender, rounded column, close to round from above, that tapers at the
  top and the bottom and shows no logs. Height, width, the widest part
  and the height the crown starts at differ from tree to tree.
- **Oak:** "can of course have separate 'platforms', but probably a bit
  less intensely in most cases, and potentially with more height than
  planar differences... mostly affecting the first row, maybe the
  second." Then: "the canopy oak forms is still not continuous enough.
  It also now exposes logs on the top which is quite odd. Oldest of row
  one is also kinda still just too wild." From below: "it's nice that
  it's not as dense from below, but it looks a bit too much like a hull,
  so I want occasional leaves volumes under that hull too, increasing in
  chance as you get closer to the hull but not completely filled in so
  you can still kinda walk around." No living limb reaches bare out of
  the foliage; one short dead limb below the crown may.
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

### Later rounds

What the owner said once the first versions were close, and the general
lesson each remark carries (the lessons are guidance, not owner rules):

- **One real species has one silhouette; a second silhouette is a second
  species.** On mangroves: "I guess we really do need different mangrove
  species." On oaks, with a photo of a wide English oak: "Others can
  certainly be more flat shaped." On birches: "Again different kinds I
  guess." Do not stretch one definition over both forms.
- **Base and crown must balance.** Mangrove: "the base might be too
  large compared to the leaves." Mangrove apple: "the roots ... appear to
  be quite a bit less intense in many cases, or at least less spread out
  as individual highly visible branches."
- **Roots vary with the tree.** Kapok: "roots should have some
  variations and not always be that large ... some trees are going to
  have quite small roots comparatively, but this should probably only be
  possibly for thin trees and also not always." Also: "could possibly
  actually have a bit more branches and slightly thinner ones ... The
  really wide ones are lower and have thick branches."
- **A dense crown still needs volume.** White oak (Quercus alba): "maybe
  it shouldn't be as perfectly leaf-dense all the way? This risks
  removing the volume feel again ... it's a bit too flat still, they
  appear to be more like spheres." Break a closed dome with a few deep
  clefts between limb lobes, not with even thinning or random holes.
- **Birch:** "kind of lacking this upwards/vertical ellipse feel that
  the large ones bring, while others have really high blobby canopies
  ... They generally also seem to vary in height a bit more." A silver
  birch is a tall upright ellipse; an aspen a bare trunk with a compact
  high crown.
- **Cacao:** "a bit less wide ... Maybe 1-2 blocks less wide. A bit
  bunched upwards more ... more cylindrical/circle-ish, not flat disk
  canopy ... I don't really see them having hangy leaves." And: "Size
  variations also appear to be pretty decent, especially leaf volume
  wise." The youngest trees were "a bit odd": a sapling is a short stem
  with a compact centred tuft, never a lopsided slab or a leaf that
  looks detached.
- **Acacia:** "the smallest variants could maybe have one leaf block on
  the top. Same with age 0.45 where the top layer could be a bit smaller
  than the lower leaf one ... without introducing another layer of
  leaves." And: "acacia trees do kind of look like upside down cones
  with a rounded top though, so I am missing the lower cone parts a bit
  + some more branches." On single bumps as a top: "almost random blocks
  thrown on top, why not add another layer to the oldest or maybe even
  second oldest variants? Maybe not as large as the other layers, and
  maybe not perfectly centered and perfectly round shaped." Round a top
  with one smaller, off-centre, uneven layer, not with scattered blocks,
  and never stack two.

Two things the rounds showed about the work itself:

- A fix that removes a fault often removes what was liked with it (the
  kapok's root mass went when fins were added; the acacia became a table
  when its canopy was closed). Compare each round's collage with the
  last one before merging.
- The isometric collage hides what sits under a wide crown. Judge an
  underside or a limb fan from a side view or in game.
