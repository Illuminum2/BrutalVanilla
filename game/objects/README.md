# objects — procedural object library

Plain Java (package `brutalvanilla.objects`, Java 25, Gson only), no Minecraft or
Fabric. It turns a species definition, a seed and an age into blocks with abstract
roles, a branch structure and attachment candidates (AOA decision 078). The game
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
  species: the conifers, `kapok.json`, `cacao.json`, `acacia.json`, `baobab.json`, `mangrove.json`, `mixed_boulder.json`, `fieldstone.json`). The build generates `definitions/index.json`, the list of
  the folder's files that `bundled()` reads from the classpath (also inside a jar).

## Determinism

Every random choice draws from its own keyed SplitMix64 stream,
`Rng.of(seed, name, keys...)` (for example the bough `"bough", tier, slot`), never
from a shared sequence. Growing a tree therefore keeps every earlier draw: the
same seed at a higher age keeps the trunk and every surviving bough with its ID
and height. Trigonometry is `StrictMath`. The same seed, definition and revision
give the same object on every machine.

Seeds are signed 64-bit integers. In JSON they travel as decimal strings
(`"9007199254740993"`), because JavaScript numbers lose integers above 2^53. A
whole JSON number is accepted too; anything else is `invalid_seed`.

## The process

```sh
./gradlew :objects:reviewJar        # writes objects/build/libs/objects-0.1.0-review.jar
java -jar objects/build/libs/objects-0.1.0-review.jar [--definitions <dir>]
```

One JSON message per line on stdin, one response per line on stdout, in order;
blank lines are skipped. stderr gets a start line (`objects: revision 5,
definitions [...]`) and the stack trace of any internal error. Without
`--definitions` the bundled definitions are used; with it, every `*.json` in the
directory (a bad file or argument exits with status 2 before serving). The framing
is fixed; later versions only add fields.

Request line:

```json
{"id": "r1", "requests": [{"definition": "aoa:fir", "seed": "482917362", "age": 0.65}],
 "definitions": {"aoa:fir": {...}}}
```

- `id` (string, required) is echoed.
- `requests` (array, required) is answered result by result, in order; one failing
  request does not stop the others. A batch gives exactly what each request gives
  alone.
- `definitions` (optional) maps an ID to a definition that overrides or adds to the
  loaded ones for this line only. The key must equal the definition's `id`.

A request:

| Field | | |
|---|---|---|
| `definition` | required | a loaded or inline definition ID |
| `seed` | required | decimal string, signed 64-bit |
| `age` | standing trees: required, in [0, 1]; the other tree forms: optional, the age the tree had; boulders: absent | 0 is a shoot, 0.25 young, 0.65 mature, 1 old. Without it a stump, broken or fallen tree draws one, see [below](#stumps-broken-and-fallen-trees); `meta.age` stays `null` |
| `environment` | optional, string values | trees: `stand` = a key of `crown.clearance` or, with a `krummholz` block, [`wind_beaten`](#krummholz) (conifer), `crown.stands` (rainforest) or `stands` (umbrella, bottle, shrub), e.g. `open`, `sheltered_stand`; stilt takes either and grows the same in both; boulders and the other tree forms: empty |
| `form` | optional, `standing` (default), `fallen`, `stump` or `broken` | `fallen` needs a definition with a `fallen` block; `stump` and `broken` work for every tree with a trunk, so not for a shrub |
| `condition` | optional, fallen, stump and broken only: `fresh`, `weathered`, `decayed` | without it the seed draws one by the weights in the definition's `fallen` block (0.25, 0.5, 0.25 without one) |

Response line: `{"id", "results": [...]}` where each result is
`{"ok": true, "object": {...}}` or `{"ok": false, "error": {"code", "message", "path"}}`.
A line that cannot be used as a whole gets `{"id": <id or null>, "error": {...}}` and
the process carries on.

The object:

| Field | |
|---|---|
| `blocks` | `[x, y, z, role, orientation]`; y = 0 is the ground layer (stilt roots and sunk fieldstones reach below it), the trunk or boulder centre at x = z = 0. Orientation is `x`, `y`, `z` (log axis) or `none` |
| `branches` | trees: `[{id, parent, blocks}]`, `blocks` are indices into `blocks`. `trunk` (parent `null`) comes first and holds the logs and the leader; krummholz has a further stem per `s<n>` and its needles in `crown`; standing boughs are `b<tier>.<slot>` (tiers counted from the lowest, parent `trunk`); the limb stubs of fallen and broken trees `stub<n>` (the tree's n-th limb, or a number past its last where it had none), the root plate of a fallen tree `roots`, a side shoot on a stump `shoot`. Every block is in exactly one branch. A bough whose trunk face is taken keeps its ID with no blocks; boulders: `[]` |
| `foliage` | indices of the needle blocks |
| `attachments` | `[{pos, face, role, branch}]`: exposed faces where something may grow. `role` is the surface role (`bark` on wood, the block's own role on exposed or rotten wood and on stone); `branch` is the branch ID or `null`. Foliage has none; down faces at y = 0 are left out |
| `meta` | `definition`, `seed` (string), `age` (or `null`), `revision` (the generator revision, an integer; a change to any output raises it), `form`, `environment` (sorted), `condition` (`null` for standing trees and boulders), `measures` |

`measures`: `height` and `width` (the larger horizontal extent) always; trees also
`clearance` (the lowest needle tier allowed), fallen trees `length`.

Error codes: `malformed_json`, `invalid_request`, `invalid_definition`,
`unsupported_shape`, `unknown_definition`, `invalid_seed`, `invalid_age`,
`invalid_environment`, `internal_error` (a bug here). Paths name the field:
`requests[0].age`, `definitions.aoa:fir.parameters.boughs.reach[1]`, and for
`--definitions` files `fir.json: parameters...`.

## Definitions

Every definition has `version` (1), `id` (`namespace:path`), `family`, `shape`,
`parameters`, optional `materials` and, for trees, optional `fallen`. Every field
listed is required unless marked; unknown fields are errors.

`materials` maps the family's slots to roles. Slots are fixed per family in
`roles.json`; a role is any `[a-z][a-z0-9_]*`, so a definition may introduce one.
Missing slots take the default:

| Family | Slot → default role |
|---|---|
| tree | `trunk` → `wood`, `surface` → `bark`, `needles` → `foliage`, `leaves` → `foliage`, `branch` → `branch`, `root` → `root`, `exposed` → `exposed_wood`, `rotten` → `rotten_wood` |
| boulder | `mass` → `bed`, `vein` → `vein`, `inclusion` → `inclusion` |

### Stumps, broken and fallen trees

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

### tree / conifer (083)

| Parameter | |
|---|---|
| `growth` | `[{age, height, radius}]` from age 0 to 1; heights never fall. Height and radius are interpolated at the request's age |
| `crown.leader` | needle blocks on top of the logs |
| `crown.clearance` | lowest needle tier per stand; `open` is required |
| `crown.skirt_rise` | age range over which a stand's clearance rises from `open` to its own value (boughs below are shed) |
| `crown.gap` | 0–8: blocks between the clearance and the lowest leaf, so low limbs show under the crown; a short tree keeps two leaf layers above it |
| `crown.profile` | crown radius factor over relative crown height, `[[h, factor], ...]` from 0 to 1 |
| `boughs.tier_spacing`, `boughs.per_tier` | integer ranges: blocks between tiers, boughs per tier |
| `boughs.reach` | bough length as a share of the local crown radius |
| `needles.shape` | `fan` (the only one) |
| `needles.max_width` | odd: widest fan, in blocks |
| `needles.tip_lift`, `needles.lift_chance` | blocks a long fan's tip turns up, and how often |

Optional keys; each default reproduces the fir's output:

| Parameter | Default | |
|---|---|---|
| `crown.prune` | none | open-ground self-pruning: `[[age, blocks], ...]`, extra bare trunk above `open` by age |
| `crown.collar` | `false` | needles on the faces of the last log that no tier reached (no bare log under the leader) |
| `crown.tip_cover` | `0` | blocks of the leader, from below, with needles on their four faces, so the tip is no bare spike |
| `crown.broken_top` | none | `{from, chance}`: this share of seeds loses its top at some age from `from` to 1; the tree grows no higher and its leader stands beside the last log, a side shoot that took over |
| `crown.nod` | `[0, 0]` | integer range up to 5, drawn per seed: blocks the tip bends over to one side, each hanging one lower (hemlock); at most a quarter of a small tree's height |
| `crown.young` | none | `{ages, profile, width, step}`: up to the first age a small tree's crown has this profile and fan width, from the second on the grown one's. Every second tier has the reach `step`; its boughs carry no wood or raised tips |
| `crown.old_profile` | none | `{from, profile, chance}`: from this age on the crown changes from `profile` to this one, which it has at age 1 (Douglas-fir: a cone that turns into a broad, flat crown). `chance`, 1 by default, is the share of seeds that change; those with a `trunk.wide` come first (Sitka Spruce: now and then a mighty old tree) |
| `trunk.wide` | none | `{from, chance, share}`: from an age this share of seeds has a trunk of 2×2 logs, towards +x and +z, up to a share of its height |
| `trunk.flare` | none | `{from, roots, height}`: from an age, root blocks against this many sides of the trunk (integer range), each this high |
| `boughs.limb` | none | `{from, share}`: a bough at least `from` blocks long is wood (role `branch`) along this share of its length, with needles over it |
| `boughs.spacing` | none | factor on the tier spacing over the share of the seed's grown height, `[[h, factor], ...]` |
| `boughs.broad_gap` | `[2, 3]` | integer range: tiers between broad tiers (the first gap takes the minimum) |
| `boughs.short_reach` | `[0.55, 0.65]` | reach of the short fans just below a broad tier |
| `boughs.between_reach` | `0.8` | reach of the intermediate fan in a three-tier interval |
| `boughs.roots` | `nearest` | `nearest`: each trunk face roots its nearest bough (every tier a cross); `own`: only a bough within 45° of the face, so a tier keeps 1–3 boughs |
| `needles.width` | `max_width` | fan width over relative crown height, `[[h, width], ...]` |
| `boughs.slope` | none | curve over the crown height of −1 to 1: blocks a bough climbs for each block out, hanging where negative; near the ground it hangs less. A clump of its `TreeProportions` stays at the height where its tier leaves the trunk |
| `boughs.slope_stray` | `0` | how far a bough's slope strays up or down from `boughs.slope`, so neighbouring tiers meet in places |
| `needles.droop`, `needles.droop_chance` | `0`, `0` | blocks a long fan's outer end steps down (needles only, up to 5), and how often |
| `needles.droop_least` | `needles.droop` | the least it steps down; each bough draws its own depth from here to `needles.droop`, less where it would hang below the clearance |
| `variation.height`, `variation.radius` | `[0.86, 1.14]`, `[0.9, 1.08]` | per-seed scale of height and radius |
| `variation.asymmetry` | `[0, 0]` | per-seed shortening of the boughs on one side (no wind or direction input), up to 0.9 |
| `variation.taper` | `[1, 1]` | a seed's exponent on the profile: above 1 a slimmer crown, below 1 a fuller one |
| `variation.slope` | `[1, 1]` | a seed's scale on `boughs.slope` |

The fir has a straight log column and a two-block needle leader. From
the skirt up, each log carries four flat fans. Each seed keeps its height
and radius scales (86–114% and 90–108%) as it grows. The first two broad
tiers are two blocks apart, then the spacing varies between two and three
blocks. A three-block interval starts with an intermediate fan at 80%
reach. The short fans just below a broad tier reach 55–65%. Each tier
turns roughly half a slot past the one below.
The fans meet around the trunk and separate toward the edges. Only the
four face neighbours of the last log carry needles, leaving the corners
open under the leader. The fir has no separate branch blocks or raised tips.

The giants of the wet coast (AOA act 7) stand 28 to 38 blocks high.
They are told apart by silhouette. Sitka Spruce is a dense spire, broad at
the foot, whose lowest arms are its longest, on root flares; in a stand its
stem is bare for 13 blocks. Douglas-fir is an open cone while young; it sheds
its low boughs even in the open and ends as a long bare bole under a flat,
broken crown of separate limbs that rise. Half the old trees of both have a
2×2 trunk below the crown. Western Hemlock is smaller and fuller towards
the top: long sprays hang from it one above the other with bays between them, and
its tip bends over by three to five blocks. Only Sitka Spruce of the three has a wind-beaten habit. Small trees have
shapes of their own: a narrow stepped cone (Sitka Spruce), a soft cone with a bent
tip (Western Hemlock) and an airy one whose trunk shows (Douglas-fir).

`fallen` (084): `length` (integer range of the log), `branches` (`broken`:
stubs of the limbs; `none`), `variants` (weights of `fresh`, `weathered`, `decayed`), and
`attachments` (what may grow on it, passed through for the game). What it makes
of them: [stumps, broken and fallen trees](#stumps-broken-and-fallen-trees).

#### Krummholz

`"environment": {"stand": "wind_beaten"}` asks a conifer for its habit where the
wind beats it down: a small tree, bent over. One to three stems rise from one root,
lean, and run out nearly level downwind; each is the path its tip has taken as it
grew, so an older tree keeps the younger one's wood. Any conifer offers it with a
`krummholz` block (fir and spruce do); without one the request fails with
`invalid_environment`. The other stands and the dead forms ignore the block.

The wind comes from the west, so the stems lean towards +x. Turn the object to fit
the place, or leave it. Needles cover the top and the lee of the stems and trail past
their tips; the foot and the upwind side stay bare. The stems are bark all round (the
`surface` role), so no end grain shows where they turn. Their only wood at y = 0 is
the root. A seedling one block high is a needle alone, with an empty `foot`.

| Parameter | |
|---|---|
| `growth` | `[{age, height, radius}]`, as above: the height with the needle over the stem, and how far downwind of the root the stem's tip lies. The stem follows both, so a height that rises early and a radius that rises late bend it over |
| `spread` | 0–0.5: how far a seed's height and radius each stray from `growth`, as a share |
| `stems` | integer range in 1–4: stems from the root; those after the first are smaller |
| `fan` | range in 0–1: how far those stems drift across the wind, in blocks per block downwind; the first drifts less |
| `flag` | integer range in 1–4: blocks of needles that trail past a stem's tip |
| `tear` | 0–0.5: the share of the needles beside the stems that the wind has torn out |

### tree / rainforest

| Parameter | |
|---|---|
| `growth` | as for the conifer: `[{age, height, radius}]`, height including the top pad, radius of the crown |
| `trunk.lean` | range: sideways drift per block of height, drawn per seed |
| `trunk.thick_from`, `trunk.thick_chance` | optional: the age from which the trunk is 2x2 from the ground to just above the old crown base, where limbs leave from it, and the share of seeds that thicken (1 unless given); without `thick_from` the trunk stays 1x1 |
| `trunk.giant_from`, `trunk.giant_chance` | optional, with `thick_from`: the age from which some thick trunks get a 3x3 foot (4 high, stepping down away from the 2x2 trunk above) and limbs 15 % longer, and the share of all seeds that do (at most `thick_chance`) |
| `buttresses` | optional: the root foot from `from_age`, full from `full_age` (1 unless given), `count`, `length` and `height` (integer ranges), fins at most one per side. Optional `small` and `medium`: the shares of seeds that never thicken whose foot stays small (a one-high collar and at most two stubs) or medium (fins at about two thirds of full size); thick seeds always get the full foot. A collar of root rings the trunk at the ground, its corners from mid-way, and from three quarters grown its sides against the trunk rise to two high; the fins grow out of it, as wide as the trunk at the stem with a sloping flank on each side, narrowing and falling in steps to a 1-wide plate at the tip. They start as two short fins and grow to the full set |
| `crown.depth` | the crown's share of the height over age, `[[age, share], ...]`; the bole below is bare |
| `crown.stands` | crown depth factor per stand; `open` is required |
| `crown.gap` | 0–8: blocks between the clearance and the lowest leaf, so low limbs show under the crown; a short tree keeps two leaf layers above it |
| `crown.profile` | limb reach factor over where it leaves the trunk, `[[h, factor], ...]` from crown base 0 to top 1 |
| `crown.dome` | blocks the outer pads sit lower than the top, per block of reach |
| `crown.bare` | optional integer, 0 unless given: blocks of bare limb between the crown base and the canopy's underside; the limb tips end above it |
| `crown.spread` | optional, 0.1 unless given: how far a seed's height and crown radius each stray from `growth`, as a share |
| `crown.sapling_until` | optional, 0 unless given: the age below which the tree is a sapling, a bare 1-2 log stem carrying a plus of leaves and a cap, 3 wide and 3-4 high in all |
| `crown.asymmetry` | range: how much longer the limbs on one side are, drawn per seed |
| `limbs.start` | trunk height of the lowest limb tier |
| `limbs.tier_spacing`, `limbs.per_tier` | integer ranges: blocks between tiers, limbs per tier |
| `limbs.reach` | range: limb reach as a share of the crown radius |
| `limbs.fork_chance` | chance a long limb forks into two tips |
| `limbs.elbow` | optional `{out, up}`, 0.45 and 0.7 unless given: where a limb flattens, as shares of its reach and its rise |
| `foliage.pad_radius` | range: leaf pad radius from the youngest crown to the widest |
| `foliage.inner_pad` | pad of a long limb half way from its elbow to its tip, as a share of its tip pad; 0 for none |
| `foliage.depth` | leaf layers where the pads overlap most; one at the rim |
| `foliage.ragged`, `foliage.holes` | how far the rim strays (share of a pad's reach); chance a thick canopy column stays open |
| `foliage.hang` | optional, 0.3 unless given: chance a thin rim column hangs a block or two lower; at 0 no column reaches more than a block below its neighbours |

The kapok (Ceiba pentandra) has a tall bare bole under a high, wide, flat dome.
Its limbs, usually 5-8 one block thick, leave from about half the height and
rise at an angle to the outer pads, so at least half of them show three or more
blocks of bare limb under the canopy; the pads on the outer limbs and on the
trunk top fuse into one piece. A root collar appears at 0.45, rings the trunk
from 0.65 and swells into a buttressed foot with four fins by 0.85; of the slim
trees a third keep a small foot and a third a medium one. About half the seeds
are stout: about 12 % lower at every age, they get a 2x2 trunk from 0.85 with
four limbs two logs thick from its lowest two tiers under a wide crown, and
about 8 % of all seeds a 3x3 foot and a wider crown at 0.95. Every trunk and branch log has a leaf above it, and no
leaf hangs to the ground. `cacao.json` (Theobroma cacao) is the same shape as
data: a small understory tree whose 2-3 block stem forks low into a dense,
rounded to upright head about 7-9 wide and nearly as tall, with no hanging
leaves; its size varies by about a quarter per seed. Below 0.4 it is a sapling. `fallen` works as for the
conifer.

### tree / umbrella

| Parameter | |
|---|---|
| `growth` | as for the conifer: `[{age, height, radius}]`, height to the top of the disc, the disc's least radius |
| `stands` | limb reach and disc radius factor per stand; `open` is required |
| `trunk.lean` | range: the trunk's sideways offset at the fork per block of its height |
| `trunk.fork` | range: where the trunk forks, as a share of the old height |
| `limbs.count` | integer range, at most 6: limbs fanning from the fork, spread evenly around it |
| `limbs.reach` | range, 0–1: a limb end's distance from the fork, as a share of the old disc radius |
| `disc.pull` | 0–1: how far the disc's centre moves from the limb ends' centroid towards the fork |
| `disc.bays` | 0–3: the deepest bay in the disc's rim, in blocks |
| `disc.crest` | range, 0–0.8: the radius of the third layer on a broad disc, as a share of the disc's; 0 leaves it out |
| `disc.hang` | 0–1: the chance that a rim block of a broad disc has a single leaf hanging under it |

The acacia is an umbrella thorn: a short leaning trunk forks low, at about a
quarter to a third of the height, into limbs that fan up and out in a V under
one thin, nearly round disc of leaves, as wide as the tree is tall or wider.
The limbs end just under the disc and span several blocks between the fork and
the disc, so the fan shows from the side; each forks once in its outer half,
where a twig turns off to one side and climbs to the disc too. The disc is
one layer at the rim and two inside, and a broad one has one smaller, uneven
third layer off its centre; under a broad disc, small pads of leaves hang along the
limbs' upper ends, clear of the rim, so the crown's underside steps down
towards the fork. The old tree's skeleton is drawn once per seed and a younger
tree shows the part below its height, so it keeps its trunk and limbs as it
grows; a young tree is a small tuft with a cap on one stem. `fallen` works as
for the conifer.

### tree / bottle

| Parameter | |
|---|---|
| `growth` | as for the conifer: `[{age, height, radius}]`, height to the top of the crown, the crown's radius |
| `stands` | limb reach factor per stand; `open` is required |
| `trunk.girth` | `[[age, radius]]`, at most 5, never falling: the trunk's radius at the ground |
| `trunk.profile` | `[[share, factor]]` from 0 to 1, never rising: the trunk's radius over its own height, as a share of the girth |
| `trunk.bole` | range, 0.3–0.8: where the trunk ends and the limbs begin, as a share of the old height |
| `trunk.flutes`, `trunk.flute_depth` | integer range, 3–9, and 0–0.3: the grooves down the trunk and their depth as a share of its radius |
| `limbs.count` | integer range, 3–8: limbs around the trunk's end; one more rises in the middle |
| `limbs.reach` | range, 0.4–1: a limb's length as a share of the crown radius |
| `tufts.radius` | range, 1–5: the radius of the flat tuft of leaves on each end |

The baobab: a trunk far too thick for its height, solid in every layer, that
narrows only at its end, where a few thick limbs leave it, fork once and carry
a wide, flat crown of separate tufts. Ridges of `root` step out at the ground
between the grooves; with a girth of 3.5 the whole foot stays within four
blocks of the origin. The old skeleton is drawn once per seed and a younger
tree shows the part below its height, so wood never disappears as it grows; a
young tree is a slim stem with one tuft. Above a girth of 2.4 the limbs are two
blocks thick up to their fork. `fallen` works as for the conifer, but a trunk
more than three blocks wide lies as a round log, its levels in line, and its
root plate sits around the log's end.

### tree / stilt

| Parameter | |
|---|---|
| `growth` | as for the conifer: `[{age, height, radius}]`, height including the crown, radius of the crown |
| `trunk.base` | integer range: the trunk's lowest log, in blocks above the ground, drawn per seed |
| `trunk.crook`, `trunk.wander` | chance per log of a one-block sideways step; the most blocks the trunk strays from its base column |
| `trunk.fork`, `trunk.fork_height` | chance the trunk forks into a second leader (branch `fork`), rising away from the lean to the trunk's top; blocks from the trunk's base to the fork (integer range) |
| `roots.depth` | blocks a root continues below the ground, into the bed |
| `roots.arch` | 1–4: how a root bends, 1 a straight strut, 2 leaves level and drops steeply |
| `roots.buttress` | whether the space under each root is filled (a flared base instead of free stilts) |
| `roots.generations` | `[{age, count, emerge, spread}]`: ages over which the roots appear, how many, where they leave the trunk (blocks above its base) and how far out they reach the ground |
| `limbs.first`, `limbs.spacing` | integer ranges: blocks from the trunk's base to the lowest limb, and between limbs |
| `limbs.reach`, `limbs.tip` | ranges: a limb's length as a share of the crown radius (at least twice its clump's radius), its tip's height as a share of the tree's (at most the trunk's top) |
| `limbs.droop` | blocks a limb's tip sinks below its highest point |
| `limbs.profile` | limb length factor over the share of the trunk, `[[h, factor], ...]` |
| `limbs.asymmetry` | how much longer the limbs on the leaning side reach |
| `limbs.shed` | `[[age, share], ...]`: the share of the trunk, from its base, whose limbs are lost |
| `leaves.radius` | `[[age, blocks], ...]`: horizontal radius of the leaf clump at a limb's tip |
| `leaves.crown` | radius of the clump over the trunk's top as a share of the crown radius; 0 makes it a clump like the others |
| `leaves.height`, `leaves.lift` | the most a clump rises or sinks from its centre, which flattens large clumps; blocks its centre sits above the wood that carries it |
| `leaves.lumps`, `leaves.ragged` | how much the crown's surface bulges and dents; chance a leaf on the underside is left out |
| `leaves.hang_chance`, `leaves.hang_length` | how often leaves hang below the underside, and how many (integer range) |

The mangrove (red mangrove, *Rhizophora*) has a slender, crooked trunk raised
on arching roots; later root generations leave the trunk higher up and reach
further out. Half the seeds fork into two leaders. Its rising limbs carry small
separate tufts (3–4 wide, 2–3 high) that sit on their tips, so wood shows
between them and nothing hangs: 1–2 tufts when young, 3–6 when mature, touching
into a few larger clumps on old trees. Its root cage stays inside the crown's
width and below two fifths of its height. The mangrove apple (*Sonneratia*) is
the leafy canopy mangrove to mix with it: 16–19 high, a low, compact flare
of buttressed roots hugging the foot, a slender trunk and a full rounded crown of large clumps.
Neither has a `fallen` block.

### tree / broadleaf

| Parameter | |
|---|---|
| `growth` | `[{age, height, radius}]` from age 0 to 1, as for the conifer; `radius` is the limbs' crown radius |
| `trunk.leader` | the trunk's height as a share of the tree's, `[[age, share], ...]` |
| `trunk.height_spread` | 0–0.4: each seed's height lies within this share either side of the growth height |
| `trunk.lean` | the most the trunk steps sideways per block up, inside the crown only |
| `trunk.flare_age`, `trunk.flare_roots` | the age from which root flares show, and how many of the four sides get one |
| `trunk.flare_height` | optional, 1: integer range, 1–8: blocks each root flare rises against the trunk at age 1, drawn per flare; it starts one block high at `flare_age` |
| `trunk.smooth` | optional, none: range, 0–1: the share of the old trunk's height from which its logs have the role `branch` (smooth bark) instead of `wood`; a seed draws one height and keeps it for life |
| `crown.clearance` | `[[age, blocks], ...]` per stand, never falling: no limb leaves the trunk and no leaf hangs below it (limbs below are shed). It is at most 0.8 of the leader's height, so a short old tree keeps a crown. Once 3 or more, leaves keep one more block clear so the tree can be walked under; `open` is required |
| `crown.spread` | optional: `{stand: factor}`, 0.25–2, on the limbs' reach and `leaves.radius` in that stand; 1 for a stand it leaves out |
| `crown.gap` | 0–8: blocks between the clearance and the lowest leaf, so low limbs show under the crown; a short tree keeps two leaf layers above it |
| `crown.profile` | a limb's reach as a share of the crown radius, over its fraction up the live crown |
| `crown.envelope` | the leaf crown's radius as a share of its widest, over its fraction up the leaf crown (a dome, an ovoid, a spindle) |
| `crown.proportion` | the leaf crown's height as a share of its width, 0.2–4 |
| `crown.fusion` | 0–1: 1 is one closed leaf shell, lower loses two-block clumps of it so the crown reads as loose masses |
| `crown.clefts` | `[min, max]`, 0–6: clefts between the outer lobes from age 0.5 |
| `crown.round` | optional, none: `{width, middle, clearance}`, a closed crown, round from above and centred on the leader, without lobes or hollow. Each is a range a seed draws from: a factor on `leaves.radius` (0.5–2), the share of the crown's height at which the middle of `crown.envelope` lies (0.2–0.8), and a factor on `crown.clearance` (0–2) |
| `crown.tufts` | optional, none: `[min, max]`, 0.2–1.5: an open crown of a tuft at every living limb's end and the leader's top instead of one leaf crown. The range is a tuft's half height as a share of its radius; the crown's other fields then only shape the limbs |
| `crown.under` | optional, none: `{chance, depth}`, small leaf masses in the hollow: how likely one is right under the shell, and how many blocks below it the chance reaches 0; it falls fastest near the shell. One also wraps each living limb's end |
| `limbs.lowest`, `limbs.tier_spacing`, `limbs.per_tier` | height of the lowest tier, blocks between tiers, limbs per tier |
| `limbs.reach` | a limb's length as a share of the local crown radius |
| `limbs.rise`, `limbs.rise_jitter`, `limbs.bend` | degrees above level where a limb leaves the trunk (at the crown's base and its top), how far that strays, and degrees it levels out per block |
| `limbs.climb` | optional, 0–80, 0: degrees at which a limb that leaves the trunk below the leaves climbs at least until it is among them, each to its own height; it reaches as far out as without. The lowest limbs then leave the trunk one by one |
| `limbs.overtop` | optional, 0–8, 1: blocks limbs may climb over the old tree's top log before they level out |
| `limbs.split_at`, `limbs.split_angle` | where along a limb it forks once, in blocks, and the angle of the fork |
| `dead.age`, `dead.chance`, `dead.stub` | from which age, and how likely, one low limb below the leaf crown is dead: a bare stub of `stub` logs; a tree with fewer than four limbs from the trunk loses none |
| `leaves.radius` | blocks the leaf crown reaches past a limb's end, by age |
| `leaves.roughness` | 0–0.8: half this share of the crown's outermost leaves is missing |

Each limb walks out from a trunk face along a fixed path that levels out as it
goes and may fork once. One leaf crown covers the leader's top and every living
limb's end: an envelope centred a little off the trunk toward the limb ends,
whose outline bulges at each limb end and sinks in the bays between, and whose
top rises 1–3 blocks over each limb end. From age 0.5 a crown may have a few
clefts: slots 2–3 blocks wide, in the widest gaps between its outer lobes and at
least 60° apart, running 3–5 blocks (at most 0.4 of the crown's radius) in from
the rim and up from the bottom to 0.8 of the crown's height, so the top stays
closed. A cleft is lined with leaves: a limb that crosses it shows from the side,
but not the trunk. Leaves a cleft cuts off from the crown are dropped. Its leaves are a shell two blocks thick
on the top and sides and open underneath, so the limbs show from below. Every
living log is covered from straight above, every limb end and the leader's top
by at least two leaves; leaves not touching the wood through other leaves are
dropped. A young crown has at least three layers. The bundled species differ by
parameters only: `white_oak` (*Quercus alba*, a broad ball about 0.8 as high as
wide, 3–4 clefts), `english_oak` (*Quercus robur*, a dome about half as high as
wide over low near-level limbs, 3–4 clefts), `swamp_oak`
(*Quercus bicolor*, lower and broader than the other oaks, on a base of four
root flares up to 3 high), `silver_birch` (*Betula pendula*,
an upright ellipse about twice as high as wide from a third of the height, 2–3
slits), `aspen` (*Populus tremuloides*, a compact ovoid on a bare trunk for about
60% of the height), `poplar` (Lombardy poplar, a closed `round` column)
and `southern_magnolia` (*Magnolia grandiflora*, a dense broad cone to low down,
narrower over a high stem in a stand). Two have an open crown of `tufts`, with sky
between them and their forks in view: `japanese_mountain_cherry` (*Prunus
jamasakura*, wide and irregular over low forks) and `darwin_woollybutt`
(*Eucalyptus miniata*, a long bare trunk, rough below and smooth above, that divides
high up into steep limbs). The oaks' limbs climb into the leaves,
and a few leaf masses hang in their hollow.

### tree / shrub

| Parameter | |
|---|---|
| `growth` | as for the conifer: `[{age, height, radius}]`, height including the leaves, radius of the whole thicket |
| `height_spread` | 0–0.3: a seed's height varies by this share up and down |
| `stands` | `{name: {height, spread}}`: each stand's factors on the height and the radius; `open` is required and the default |
| `stems.count`, `stems.joining` | how many stems, the one in the middle included (integer range); the ages at which the second and the last have come up |
| `stems.height`, `stems.foot`, `stems.reach` | ranges: a stem's height as a share of the first one's, blocks from the middle to its foot, how far out its leaves reach as a share of the radius |
| `leaves.radius` | blocks a stem's leaves reach around its end, by age |
| `leaves.ground` | `0` if left out: the chance that a stem around the first one has leaves down to the ground |
| `leaves.flat` | range, 0.2–1.5: their half height as a share of that radius |
| `leaves.roughness` | 0–1: the chance that a leaf at the rim is missing |

Several stems stand on feet of their own around the first one (`trunk`; the others
are `b0.<slot>`), lean outwards and each carry a tuft of leaves, so the thicket's top
is uneven and its stems show below, except where one has leaves to the ground. An old thicket's stems are drawn first and a
younger one shows those that have come up; a stem without room beside the others is
left out. It has no stump, broken or fallen form. The bundled species is
`gambel_oak` (*Quercus gambelii*); its `wind_beaten` stand is a lower one.

### boulder / rounded

| Parameter | |
|---|---|
| `radius`, `squash` | ranges: horizontal radius, height as a share of it |
| `roughness` | surface noise, 0–1 |
| `fractured` | a cut facet and a crack |
| `vein_width` | vein thickness in blocks (one plane through the boulder) |
| `inclusions` | chance per bed block of becoming an inclusion |

The boulder is a squashed, rough ellipsoid partly sunk below y = 0, so it rests
on its flat underside; the largest connected piece is kept.

### boulder / fieldstone

| Parameter | |
|---|---|
| `size` | range, 1–16: the longest side in blocks; short ones are the more common |
| `outlines` | weights of `rounded`, `slab` (flat, tilted), `wedge` (rising from a low edge) and `split` (a gap down to the ground; under 3.5 blocks it is a rounded stone) |
| `sunk` | range, 0–0.6: the share of the height below ground |
| `roughness` | surface noise, 0–0.5 |
| `vein`, `inclusion` | ranges: the shares of the second and the third stone |

`fieldstone.json` gives stones of 1 to about 6 blocks. Stones of 3 blocks and more lie partly at
y below 0, where they replace the ground. The
second and the third stone lie in patches; a stone of under 6 blocks is all `mass`, one of under 16 has no
`inclusion`.

## Adding a shape

Each new tree shape is built in its own files, so several shapes can be built at
once without touching a shared file. The dispatch (`Generator`, `ShapeParameters`,
`DefinitionReader`), the generated definition index and the `tree` slots in
`roles.json` already cover `broadleaf`, `rainforest`, `stilt`, `umbrella`,
`bottle` and `shrub`. A shape worker owns:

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

## Reviewing tree shape

Before tuning a species, describe what should identify it at a distance
and where a player should be able to walk. Pick a reference seed and
young, mature and old ages. The fir below illustrates the checks. Its
dimensions and branch pattern belong to that species.

Vary the whole tree first, then groups of branches, then individual tips.
Keep proportions and branch identities stable across ages. If a grove
looks too regular, vary height, spread and the distance between large
boughs. If it looks scattered, reduce angle jitter and fill short fans
before narrowing the range of tree sizes. Change one thing per comparison.

Use the [objects viewer](../../tools/review/README.md) with the review jar.
Keep the same seeds and camera scale between passes. Rebuild the jar and
restart the viewer after Java changes. Check the revision on a replay.

1. Start with the reference at all three ages. View each from
   a side and a diagonal in plain colours. Trace the outline from the tip
   down to the widest fans. Look for an exposed pole, a blunt cap or a
   straight wall down the sides. Textures can wait until the outline works.
2. Turn the tree. Daylight should move between boughs. If a gap runs all
   the way around the trunk, check which faces start a fan at each height.
   Skipping whole levels makes stacked shelves. Check each long tip from
   above too. A lone block with a hole beside it can look like noise even
   when a face-connected path reaches the trunk. Vary groups of needles
   together and keep the gaps at the edges. If the tip looks square,
   check the corners of the last tier from a diagonal. Compare a change
   to that tier alone before changing fan spacing or rotation.
3. Compare consecutive seeds at one age, angle and scale before sweeping
   the age slider. Check variation in height, width and fan spacing. Watch
   for straight columns when two short tiers meet. Share matched stills
   with seed labels so reviewers can compare without the viewer. Replay
   the weakest seed as well as the reference. Watch for repeated gaps,
   floating tips and branches that vanish and return. Check branch
   IDs and connections with the growth tests.
4. Compare the same mature seeds in open ground and a sheltered stand
   using the jar's environment input. Check passage at eye level in game.
   Report the seeds, angles, ages and any views still unchecked. Ask the
   owner to choose from matched views before settling the shape.

## Tested examples

`./gradlew :objects:test`. `examples/` holds the inputs and committed
outputs; `./gradlew :objects:test -PupdateExamples` rewrites the outputs (review
the diff).

| File | |
|---|---|
| `replay.jsonl` → `replay/*.json` | the four Wave 1 replay cases (AOA `requests.jsonl`): fir 482917362 at 0.25 (6 high, 3 wide, 18 blocks), 0.65 (13 × 7, 129 blocks), 1.0 (16 × 7, 160 blocks); mixed boulder 9007199254740993 (5 × 3, 30 blocks) |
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
