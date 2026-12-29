# tree / conifer

Every field of the conifer's `parameters`: firs, spruces, pines, larch. The standing tree
is built by `TreeGenerator`, the wind-beaten one by `KrummholzGenerator`.
Code: `game/objects/src/main/java/brutalvanilla/objects/ConiferParameters.java` (fields), `ConiferProportions.java`,
`ConiferGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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

`fallen`: `length` (integer range of the log), `branches` (`broken`:
stubs of the limbs; `none`), `variants` (weights of `fresh`, `weathered`, `decayed`), and
`attachments` (what may grow on it, passed through for the game). What it makes
of them: [stumps, broken and fallen trees](dead-forms.md).

## Krummholz

`"environment": {"stand": "wind_beaten"}` asks a conifer for its habit where the
wind beats it down: a small tree, bent over. One to three stems rise from one root,
lean, and run out nearly level downwind; each is the path its tip has taken as it
grew, so an older tree keeps the younger one's wood. Any conifer offers it with a
`krummholz` block (fir, spruce and Sitka spruce do); without one the request fails with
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
