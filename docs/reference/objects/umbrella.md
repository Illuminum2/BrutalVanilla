# tree / umbrella

Every field of the umbrella tree's `parameters`: acacia.
Code: `game/objects/src/main/java/brutalvanilla/objects/UmbrellaParameters.java` (fields), `UmbrellaProportions.java`,
`UmbrellaGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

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
