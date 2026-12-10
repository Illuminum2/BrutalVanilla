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
| `boar_bristle.hex` | New | Wild boar bristles, 7 shades: hue 12° to 34°, saturation 0.10 to 0.22, lightness 0.10 to 0.43; greyer and darker than `bear_fur` |
| `boar_snout.hex` | New | Wild boar snout skin, 5 shades: hue 347° to 16°, saturation 0.12 to 0.14, lightness 0.15 to 0.47 |
| `boar_tusk.hex` | New | Wild boar tusks, 4 shades of ivory: hue 37° to 45°, saturation 0.17 to 0.44, lightness 0.42 to 0.84 |
| `red_deer_coat.hex` | New | Red deer summer coat, 7 shades: hue 8° to 30°, saturation 0.30 to 0.48, lightness 0.14 to 0.55; redder and more saturated than `bear_fur` |
| `capercaillie_dark.hex` | New | Capercaillie plumage, 5 shades: hue 216° to 220°, saturation 0.10 to 0.19, lightness 0.09 to 0.28. Blue-black, the cool shadows of the neck and back |
| `capercaillie_red.hex` | New | Capercaillie brow, 4 shades: hue 1° to 3°, saturation 0.65 to 0.71, lightness 0.22 to 0.44 |
| `capercaillie_horn.hex` | New | Capercaillie beak, 4 shades: hue 42° to 45°, saturation 0.09 to 0.17, lightness 0.36 to 0.64 |
| `capercaillie_white.hex` | New | Capercaillie shoulder patch and fan tips, 4 shades: hue 60° to 75°, saturation 0.02 to 0.04, lightness 0.44 to 0.86 |
| `goblin_skin.hex` | New | Goblin skin, dull olive green-grey, 7 shades: hue 105° to 63°, saturation 0.11 to 0.22, lightness 0.15 to 0.63 |
| `goblin_eye.hex` | New | Goblin eyes and teeth, 3 shades amber to pale yellow: hue 38° to 56°, saturation 0.75 to 0.85, lightness 0.32 to 0.68 |
| `goblin_skin_black.hex` | New | Black goblin skin, near-black olive grey, 6 shades: hue 110° to 70°, saturation 0.06 to 0.12, lightness 0.09 to 0.37 |
| `marmot_fur.hex` | New | Alpine marmot fur, grizzled grey-brown, 8 shades: hue 16° to 37°, saturation 0.14 to 0.33, lightness 0.13 to 0.63; between `boar_bristle` and `bear_fur` |
| `crocodile_scales.hex` | New | Olive crocodile scales, 7 shades: hue 93° to 50°, saturation 0.11 to 0.18, lightness 0.17 to 0.49 |
| `crocodile_tooth.hex` | New | Crocodile teeth and claws, 4 shades: hue 42° to 47°, saturation 0.20 to 0.50, lightness 0.61 to 0.90 |
| `crocodile_tongue.hex` | New | Crocodile tongue, 4 shades: hue 352° to 9°, saturation 0.28 to 0.46, lightness 0.42 to 0.68 |
| `ibex_grey.hex` | New | Grey-white hair of an old ibex, 4 shades: hue 228° (cool, darkest) to 43° (warm, lightest), saturation 0.02 to 0.23, lightness 0.53 to 0.85 |
| `eagle_white.hex` | New | White feather patches (young golden eagle), 4 shades from cool grey to warm cream: hue 226° to 44°, saturation 0.03 to 0.33, lightness 0.52 to 0.87 |
| `heron_plumage.hex` | New | Grey heron plumage, slate blue-grey to cream white, 8 shades: hue 222° to 205° (greys), 48° to 45° (the two whites), saturation 0.07 to 0.14, lightness 0.23 to 0.90 |
| `heron_black.hex` | New | Grey heron black (plume, eye stripe, wing tips), 3 shades: hue 230° to 225°, saturation 0.10 to 0.12, lightness 0.10 to 0.21 |
| `heron_bill.hex` | New | Grey heron bill, legs and eye, olive-ochre to yellow, 5 shades: hue 52° to 42°, saturation 0.30 to 0.72, lightness 0.24 to 0.64 |
| `rhino_hide.hex` | New | White rhinoceros hide, dusty warm grey-brown, 7 shades: hue 8° to 33°, saturation 0.08 to 0.15, lightness 0.22 to 0.64 |
| `rhino_hide_old.hex` | New | Old rhinoceros hide (old form), near-neutral grey, 7 shades: hue 20° to 44°, saturation about 0.03, lightness 0.23 to 0.65 |
| `squirrel_fur.hex` | New | Red squirrel fur, rusty red, 7 shades: hue 4° to 32°, saturation 0.32 to 0.68, lightness 0.12 to 0.64; the darkest for eyes and nose |
| `squirrel_cream.hex` | New | Red squirrel belly, chest and throat, 4 shades: hue 30° to 45°, saturation 0.28 to 0.58, lightness 0.58 to 0.88 |
| `squirrel_dark.hex` | New | Dark red squirrel coat (dark variant), near-black brown with a red cast, 6 shades: hue 8° to 28°, saturation 0.22 to 0.34, lightness 0.08 to 0.41 |
| `squirrel_grey.hex` | New | Red squirrel winter coat (winter variant), warm grey-brown, 7 shades: hue 12° to 30°, saturation 0.10 to 0.22, lightness 0.15 to 0.64 |
| `skunk_black.hex` | New | Striped skunk black fur, glossy brown-black, 6 shades: hue 260° (cool) to 5° (warm), saturation 0.06 to 0.12, lightness 0.09 to 0.28; no pure black, beside `heron_black` and `panda_brown` |
| `frog_skin.hex` | New | Common frog skin, orange-brown, 7 shades: hue 8° to 35°, saturation 0.34 to 0.54, lightness 0.13 to 0.65; between `bear_fur` and `squirrel_fur`, less red than the squirrel; the darkest two for blotches, the mask and the pupils |
| `frog_skin_warm.hex` | New | Common frog warm coat, muddy pale grey-brown, 7 shades: hue 20° to 40°, saturation 0.10 to 0.20, lightness 0.17 to 0.69; greyer and lighter than `rhino_hide` |
| `frog_skin_cold.hex` | New | Common frog cold coat, muted green, 7 shades: hue 160° (cool, dark) to 85° (warm, light), saturation 0.22 to 0.27, lightness 0.10 to 0.51; greener than `goblin_skin`, darker than `pike_scale`'s top |
| `tadpole_skin.hex` | New | Common frog tadpole, near-black brown, 5 shades: hue 230° (darkest) to 35°, saturation 0.10 to 0.26, lightness 0.08 to 0.35; darker than the bottom of `frog_skin` |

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
| `pike_scale.hex` | New | Pike back and flanks, 7 shades dark cool green to warm olive: hue 150° to 68°, saturation 0.30 to 0.38, lightness 0.10 to 0.53 |
| `pike_belly.hex` | New | Pike belly and pale spots, 4 shades of cream: hue 60° to 48°, saturation 0.18 to 0.45, lightness 0.55 to 0.88 |
| `pike_fin.hex` | New | Pike fins, 5 shades dark red-brown to orange: hue 355° to 30°, saturation 0.30 to 0.50, lightness 0.14 to 0.54 |
| `lynx_fur.hex` | New | Eurasian lynx coat, tawny grey-brown, 7 shades: hue 16° to 38°, saturation 0.20 to 0.40, lightness 0.17 to 0.69; greyer and lighter than `bear_fur` |
| `lynx_cream.hex` | New | Lynx belly, chin and inner ears, 5 shades of cream: hue 28° to 45°, saturation 0.12 to 0.32, lightness 0.46 to 0.88 |
| `lynx_dark.hex` | New | Lynx ear tufts, tail tip and spots, 4 near-black warm greys: hue 14° to 26°, saturation 0.10 to 0.17, lightness 0.08 to 0.26 (no pure black) |
| `lynx_fur_red.hex` | New | Reddish lynx coat (spotted variant), 7 shades: hue 10° to 34°, saturation 0.32 to 0.55, lightness 0.18 to 0.66 |
| `lynx_fur_grey.hex` | New | Pale grey winter lynx coat (snow variant), 7 shades: hue 220° (cool) to 40° (warm), saturation 0.05 to 0.11, lightness 0.22 to 0.81 |
