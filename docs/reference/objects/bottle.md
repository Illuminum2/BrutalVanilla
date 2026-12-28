# tree / bottle

Every field of the bottle tree's `parameters`: baobab.
Code: `game/objects/src/main/java/brutalvanilla/objects/BottleParameters.java` (fields), `BottleProportions.java`,
`BottleGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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
