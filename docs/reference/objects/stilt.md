# tree / stilt

Every field of the stilt-rooted tree's `parameters`: mangroves.
Code: `game/objects/src/main/java/brutalvanilla/objects/StiltParameters.java` (fields), `StiltProportions.java`,
`StiltGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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
