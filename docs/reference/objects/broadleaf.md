# tree / broadleaf

Every field of the broadleaf tree's `parameters`: oaks, birch, aspen, poplar, magnolia.
Code: `game/objects/src/main/java/brutalvanilla/objects/BroadleafParameters.java` (fields), `BroadleafProportions.java`,
`BroadleafGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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
