# tree / rainforest

Every field of the rainforest tree's `parameters`: kapok, cacao.
Code: `game/objects/src/main/java/brutalvanilla/objects/RainforestParameters.java` (fields), `RainforestProportions.java`,
`RainforestGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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
