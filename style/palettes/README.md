# Palettes

Colour ramps for our textures, one `.hex` file per material: one `RRGGBB`
per line, ordered dark to light, nothing else in the file. Blockbench,
Aseprite and most pixel editors load it as a palette. Every colour in a
texture comes from one of these ramps, and a mob's card lists the ramps it
uses ([palette rule](../style-guide.md#textures)).

| Ramp | Kind | Made from |
|---|---|---|
| `bear_fur.hex` | New | Brown bear fur, 7 shades: hue 12° to 35°, saturation 0.24 to 0.40, lightness 0.15 to 0.54 (HSL), calibrated against vanilla's brown panda and chestnut wolf |
| `bear_muzzle.hex` | New | Brown bear muzzle, 5 shades: hue 24° to 38°, saturation 0.28 to 0.44, lightness 0.36 to 0.68 |
| `badger_grey.hex` | New | Badger back fur, grizzled grey, 7 shades: hue 232° (cool) to 40° (warm), saturation 0.01 to 0.13, lightness 0.20 to 0.73 |
| `badger_dark.hex` | New | Badger legs, belly and face stripes, near-black, 5 shades: hue 252° to 20°, saturation 0.03 to 0.08, lightness 0.12 to 0.28 |
| `badger_white.hex` | New | Badger face and ear rims, off-white, 5 shades: hue 231° to 43°, saturation 0.02 to 0.32, lightness 0.57 to 0.89 |

## Adding a ramp

1. Look for an existing ramp first; reuse beats a near-duplicate.
2. Name the file after the material, `snake_case`: a vanilla ramp after the
   vanilla material it is sampled from (`oak_planks.hex`), a new ramp after
   what it colours (`otter_fur.hex`).
3. A vanilla ramp: the shades the vanilla texture uses, dark to light. A new
   ramp follows the [palette rule](../style-guide.md#textures): about 4 to 8
   shades, darker shades cooler, highlights warmer. Check it next to the
   vanilla ramps of similar materials.
4. Add a row to the table above: kind, and what it was sampled or derived
   from (for a new ramp, its hue, saturation and lightness range).
5. The new ramp is reviewed with the texture that first uses it.
