# Boulders

Every field of the two boulder shapes, `rounded` and `fieldstone`.
Code: `game/objects/src/main/java/brutalvanilla/objects/BoulderParameters.java`,
`BoulderGenerator.java`, `FieldstoneParameters.java`,
`FieldstoneGenerator.java`. The fields every definition shares:
[definition format](definition-format.md).

## boulder / rounded

| Parameter | |
|---|---|
| `radius`, `squash` | ranges: horizontal radius, height as a share of it |
| `roughness` | surface noise, 0–1 |
| `fractured` | a cut facet and a crack |
| `vein_width` | vein thickness in blocks (one plane through the boulder) |
| `inclusions` | chance per bed block of becoming an inclusion |

The boulder is a squashed, rough ellipsoid partly sunk below y = 0, so it rests
on its flat underside; the largest connected piece is kept.

## boulder / fieldstone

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
