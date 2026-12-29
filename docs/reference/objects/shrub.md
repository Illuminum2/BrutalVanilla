# tree / shrub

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
