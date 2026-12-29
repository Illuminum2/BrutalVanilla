# Trees by shape

What makes each shape look right, with what the owner said about it.

## Per shape

| Shape | Species | Notes |
|---|---|---|
| `conifer` | fir, spruce, white spruce, balsam fir, black spruce, larch, Siberian larch, Sitka spruce, western hemlock, Douglas-fir | Needle fans on tiers, no branch logs; only the long limbs of the two giants, Sitka spruce and Douglas-fir, are wood inside, never bare from above. A narrow spindle (black spruce) still needs irregular tiers. Larch (Larix): a slender cone of short, tapering boughs, a few to every layer, with longer ones and gaps every two or three layers; airier than spruce and fir, but the trunk does not show within the crown and no tier reads as a plate; many old ones have lost their top. Siberian larch: a light, irregular crown under a strong upright leader; boughs of uneven length at uneven heights, never bare trunk rings at regular intervals. Sitka spruce: a dense dominant spire, broadest at its low arms; a few old ones keep heavy arms far up. Western hemlock: a full, uneven crown of long sprays that hang apart, and a bent tip of varying length; it must differ from the spruce in plain black outline. Douglas-fir: a tall bare bole under a flat, broken crown of separate rising limbs; young, an open cone; its boughs merge in places, since evenly spaced shelves read as a stack of plates. Conifers of a few blocks need a shape of their own, or they are all the same box with a skirt. Flat fans on every tier make all conifers the same stack: the slope of the boughs (`boughs.slope`) and the crown's outline set species apart. Krummholz is no species but a habit: fir, spruce and Sitka spruce grow as a small tree bent over to the east, its stem bare at the root and its needles in the lee, when the request's stand is `wind_beaten` ([README](../reference/objects/conifer.md#krummholz)); how often it stands where is the pack's choice |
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
