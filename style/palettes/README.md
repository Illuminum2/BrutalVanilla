# Palettes

This directory is the source of truth for shared colour ramps. Edit a
ramp here and check the assets that use it. Consumers can pin copies to
a reviewed commit.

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
| `cat_eye_blue.hex` | New | Siamese cat eyes, 3 shades deep to light clear blue: hue 208° to 197°, saturation 0.55 to 0.70, lightness 0.38 to 0.72 |
| `capercaillie_white.hex` | New | Capercaillie shoulder patch and fan tips, 4 shades: hue 60° to 75°, saturation 0.02 to 0.04, lightness 0.44 to 0.86 |
| `goblin_skin.hex` | New | Goblin skin, dull olive green-grey, 7 shades: hue 105° to 63°, saturation 0.11 to 0.22, lightness 0.15 to 0.63 |
| `goblin_eye.hex` | New | Goblin eyes and teeth, 3 shades amber to pale yellow: hue 38° to 56°, saturation 0.75 to 0.85, lightness 0.32 to 0.68 |
| `goblin_skin_black.hex` | New | Black goblin skin, near-black olive grey, 6 shades: hue 110° to 70°, saturation 0.06 to 0.12, lightness 0.09 to 0.37 |
| `marmot_fur.hex` | New | Alpine marmot fur, grizzled grey-brown, 8 shades: hue 16° to 37°, saturation 0.14 to 0.33, lightness 0.13 to 0.63; between `boar_bristle` and `bear_fur` |
| `crocodile_scales.hex` | New | Olive crocodile scales, 7 shades: hue 93° to 50°, saturation 0.11 to 0.18, lightness 0.17 to 0.49 |
| `sea_turtle_shell.hex` | New | Green sea turtle carapace, 7 shades dark cool olive to warm tan: hue 66° to 46°, saturation 0.15 to 0.35, lightness 0.13 to 0.53 |
| `sea_turtle_skin.hex` | New | Sea turtle head and flipper skin, 6 shades cool dark grey to warm grey-tan: hue 180° to 41°, saturation 0.04 to 0.13, lightness 0.16 to 0.53 |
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
| `beef.hex` | Vanilla | Sampled from vanilla's `beef` item texture (26.3), all 8 shades: hue 2° to 11°, saturation 0.68 to 0.84, lightness 0.15 to 0.68; most texels `ad1d17`. Anchor of the red meat ramps ([meat guide](../../docs/items/meat.md)) |
| `cooked_beef.hex` | Vanilla | Sampled from vanilla's `cooked_beef` item texture, all 9 shades: hue 14° to 19°, saturation 0.39 to 0.53, lightness 0.11 to 0.43. Anchor of the cooked red meat ramps |
| `porkchop.hex` | Vanilla | Sampled from vanilla's `porkchop` item texture, all 8 shades (flesh and rind): hue 0°, saturation 0.34 to 1.00, lightness 0.23 to 0.89. Anchor of the pale meat ramps |
| `cooked_porkchop.hex` | Vanilla | Sampled from vanilla's `cooked_porkchop` item texture, all 10 shades: hue 37° to 45°, saturation 0.35 to 0.50, lightness 0.26 to 0.78 |
| `mutton.hex` | Vanilla | Sampled from vanilla's `mutton` item texture, all 9 shades: hue 2° to 5°, saturation 0.58 to 0.84, lightness 0.15 to 0.71 |
| `cooked_mutton.hex` | Vanilla | Sampled from vanilla's `cooked_mutton` item texture, all 9 shades: hue 12° to 19°, saturation 0.29 to 0.53, lightness 0.11 to 0.50 |
| `chicken.hex` | Vanilla | Sampled from vanilla's `chicken` item texture, all 9 shades (flesh, skin, bone end): hue 12° to 27°, saturation 0.32 to 1.00, lightness 0.40 to 0.93. Anchor of the poultry ramps |
| `cooked_chicken.hex` | Vanilla | Sampled from vanilla's `cooked_chicken` item texture, all 9 shades: hue 20° to 27°, saturation 0.55 to 0.70, lightness 0.21 to 0.80 |
| `meat_chicken_raw.hex` | New | Raw chicken flesh, peach pink, at the `chicken` anchor, 5 shades: hue 12° to 19°, saturation 0.32 to 1.00, lightness 0.40 to 0.93 ([meat guide](../../docs/items/meat.md)) |
| `meat_chicken_cooked.hex` | New | Cooked chicken flesh, golden brown, at the `cooked_chicken` anchor, 5 shades: hue 18° to 38°, saturation 0.50 to 0.58, lightness 0.26 to 0.72 ([meat guide](../../docs/items/meat.md)) |
| `meat_capercaillie_raw.hex` | New | Raw capercaillie flesh, dark crimson, the darkest of the four whole birds, 5 shades: hue 335° to 3°, saturation 0.46 to 0.52, lightness 0.11 to 0.51 ([meat guide](../../docs/items/meat.md)) |
| `meat_capercaillie_cooked.hex` | New | Cooked capercaillie flesh, dark brown, 5 shades: hue 0° to 19°, saturation 0.35 to 0.40, lightness 0.09 to 0.36 ([meat guide](../../docs/items/meat.md)) |
| `meat_heron_raw.hex` | New | Raw heron flesh, dark red-brown, warmer and lighter than the capercaillie's, 5 shades: hue 355° to 20°, saturation 0.40 to 0.46, lightness 0.17 to 0.62 ([meat guide](../../docs/items/meat.md)) |
| `meat_heron_cooked.hex` | New | Cooked heron flesh, warm mid brown, 5 shades: hue 12° to 30°, saturation 0.38 to 0.43, lightness 0.15 to 0.52 ([meat guide](../../docs/items/meat.md)) |
| `meat_gull_raw.hex` | New | Raw herring gull flesh, greyed rose-brown, the least saturated of the birds, 5 shades: hue 345° to 15°, saturation 0.24 to 0.32, lightness 0.20 to 0.66 ([meat guide](../../docs/items/meat.md)) |
| `meat_gull_cooked.hex` | New | Cooked herring gull flesh, grey-brown, 5 shades: hue 17° to 34°, saturation 0.16 to 0.22, lightness 0.17 to 0.57 ([meat guide](../../docs/items/meat.md)) |
| `rabbit.hex` | Vanilla | Sampled from vanilla's `rabbit` item texture, all 7 shades: hue 12° to 26°, saturation 0.32 to 0.96, lightness 0.40 to 0.91. Anchor of the small game ramps |
| `cooked_rabbit.hex` | Vanilla | Sampled from vanilla's `cooked_rabbit` item texture, all 7 shades: hue 21° to 25°, saturation 0.54 to 0.63, lightness 0.21 to 0.77 |
| `cod.hex` | Vanilla | Sampled from vanilla's `cod` item texture, 5 shades, the black eye left out: hue 23° to 35°, saturation 0.32 to 0.43, lightness 0.29 to 0.76. Anchor of the fish ramps |
| `cooked_cod.hex` | Vanilla | Sampled from vanilla's `cooked_cod` item texture, 8 shades, the black eye left out: hue 23° to 66°, saturation 0.30 to 0.43, lightness 0.29 to 0.84 |
| `salmon.hex` | Vanilla | Sampled from vanilla's `salmon` item texture, its 4 red flesh shades only (skin, fins and eye left out): hue 1° to 5°, saturation 0.41 to 0.57, lightness 0.32 to 0.51 |
| `cooked_salmon.hex` | Vanilla | Sampled from vanilla's `cooked_salmon` item texture, its 4 orange flesh shades only (skin, fins and eye left out): hue 17° to 21°, saturation 0.56 to 0.69, lightness 0.29 to 0.60 |
| `meat_bison_raw.hex` | New | Raw bison flesh, deep red, 5 shades: hue 350° (cool) to 8° (warm), saturation 0.56 to 0.62, lightness 0.13 to 0.56; darker and less saturated than `beef` ([meat guide](../../docs/items/meat.md)) |
| `meat_bison_cooked.hex` | New | Cooked bison flesh, dark brown, 5 shades: hue 10° to 22°, saturation 0.38 to 0.43, lightness 0.11 to 0.39; proposed by `cook meat_bison_raw`, adjusted by hand; a step darker than `cooked_beef` |
| `meat_rabbit_raw.hex` | New | Raw rabbit flesh, pale pink, near vanilla's `rabbit`, 5 shades: hue 7° to 25°, saturation 0.33 to 0.87, lightness 0.39 to 0.91 ([meat guide](../../docs/items/meat.md)) |
| `meat_rabbit_cooked.hex` | New | Cooked rabbit flesh, golden tan, near vanilla's `cooked_rabbit`, 5 shades: hue 18° to 36°, saturation 0.50 to 0.59, lightness 0.22 to 0.82; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_marmot_raw.hex` | New | Raw marmot flesh, medium dark red, far darker than `meat_rabbit_raw`, 5 shades: hue 351° to 13°, saturation 0.47 to 0.54, lightness 0.17 to 0.66 ([meat guide](../../docs/items/meat.md)) |
| `meat_marmot_cooked.hex` | New | Cooked marmot flesh, mid brown, 5 shades: hue 10° to 28°, saturation 0.40 to 0.42, lightness 0.12 to 0.54; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_squirrel_raw.hex` | New | Raw squirrel flesh, pink-red, darker than `meat_rabbit_raw`, 5 shades: hue 354° to 20°, saturation 0.42 to 0.63, lightness 0.25 to 0.80 ([meat guide](../../docs/items/meat.md)) |
| `meat_squirrel_cooked.hex` | New | Cooked squirrel flesh, light brown, 5 shades: hue 14° to 34°, saturation 0.42 to 0.44, lightness 0.17 to 0.72; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_armadillo_raw.hex` | New | Raw armadillo flesh, pale pink, pinker than `meat_rabbit_raw`, 5 shades: hue 351° to 18°, saturation 0.36 to 0.70, lightness 0.34 to 0.88 ([meat guide](../../docs/items/meat.md)) |
| `meat_armadillo_cooked.hex` | New | Cooked armadillo flesh, pale tan, less golden than `meat_rabbit_cooked`, 5 shades: hue 20° to 38°, saturation 0.32 to 0.45, lightness 0.26 to 0.85; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_pike_raw.hex` | New | Raw pike flesh, translucent white with a pink cast, 5 shades: hue 6° to 26°, saturation 0.36 to 0.50, lightness 0.60 to 0.95; paler than `cod` ([meat guide](../../docs/items/meat.md)) |
| `meat_pike_cooked.hex` | New | Cooked pike flesh, opaque cream to golden, 5 shades: hue 30° to 44°, saturation 0.46 to 0.62, lightness 0.54 to 0.92; warmer than `cook meat_pike_raw --kind white` proposes, so it reads apart from raw without grill lines |
| `meat_shark_raw.hex` | New | Raw shark flesh, pale pink-grey, 5 shades: hue 0° to 18°, saturation 0.24 to 0.34, lightness 0.52 to 0.92; greyer than pike |
| `meat_shark_cooked.hex` | New | Cooked shark flesh, light tan, 5 shades: hue 27° to 39°, saturation 0.40 to 0.58, lightness 0.46 to 0.89; warmer than `cook meat_shark_raw --kind white` proposes, so it reads apart from raw without grill lines |
| `meat_bear_cooked.hex` | New | Cooked bear flesh, 5 shades: hue 10° to 21°, saturation 0.38 to 0.44, lightness 0.16 to 0.40; middle 16°, 0.38, 0.27; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_bear_raw.hex` | New | Raw bear flesh, 5 shades: hue 350° to 8°, saturation 0.50 to 0.56, lightness 0.13 to 0.56; middle 358°, 0.54, 0.35; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_beef_cooked.hex` | New | Cooked cattle flesh, 5 shades: hue 13° to 25°, saturation 0.42 to 0.47, lightness 0.17 to 0.42; middle 20°, 0.42, 0.29; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_beef_raw.hex` | New | Raw cattle flesh, 5 shades: hue 354° to 12°, saturation 0.68 to 0.74, lightness 0.18 to 0.61; middle 2°, 0.72, 0.40 at the vanilla `beef` anchor; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_elephant_cooked.hex` | New | Cooked elephant flesh, 5 shades: hue 14° to 25°, saturation 0.30 to 0.36, lightness 0.17 to 0.42; middle 20°, 0.30, 0.29; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_elephant_raw.hex` | New | Raw elephant flesh, 5 shades: hue 358° to 16°, saturation 0.38 to 0.44, lightness 0.14 to 0.57; middle 6°, 0.42, 0.36; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_giraffe_cooked.hex` | New | Cooked giraffe flesh, 5 shades: hue 10° to 21°, saturation 0.38 to 0.44, lightness 0.17 to 0.41; middle 16°, 0.38, 0.28; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_giraffe_raw.hex` | New | Raw giraffe flesh, 5 shades: hue 352° to 10°, saturation 0.48 to 0.54, lightness 0.14 to 0.57; middle 0°, 0.52, 0.36; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_hippo_cooked.hex` | New | Cooked hippopotamus flesh, 5 shades: hue 18° to 29°, saturation 0.32 to 0.37, lightness 0.27 to 0.55; middle 24°, 0.32, 0.42; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_hippo_raw.hex` | New | Raw hippopotamus flesh, 5 shades: hue 356° to 14°, saturation 0.42 to 0.48, lightness 0.28 to 0.71; middle 4°, 0.46, 0.50; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_mammoth_cooked.hex` | New | Cooked woolly mammoth (a guess) flesh, 5 shades: hue 12° to 23°, saturation 0.32 to 0.37, lightness 0.16 to 0.40; middle 18°, 0.32, 0.27; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_mammoth_raw.hex` | New | Raw woolly mammoth (a guess) flesh, 5 shades: hue 356° to 14°, saturation 0.42 to 0.48, lightness 0.13 to 0.54; middle 5°, 0.46, 0.33; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_moose_cooked.hex` | New | Cooked moose flesh, 5 shades: hue 7° to 19°, saturation 0.34 to 0.39, lightness 0.16 to 0.40; middle 14°, 0.34, 0.27; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_moose_raw.hex` | New | Raw moose flesh, 5 shades: hue 342° to 0°, saturation 0.52 to 0.59, lightness 0.13 to 0.54; middle 350°, 0.56, 0.33; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_musk_ox_cooked.hex` | New | Cooked musk ox flesh, 5 shades: hue 12° to 23°, saturation 0.38 to 0.44, lightness 0.16 to 0.40; middle 17°, 0.38, 0.27; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_musk_ox_raw.hex` | New | Raw musk ox flesh, 5 shades: hue 357° to 14°, saturation 0.48 to 0.54, lightness 0.13 to 0.56; middle 4°, 0.52, 0.35; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_ostrich_cooked.hex` | New | Cooked ostrich flesh, 5 shades: the bison cooked ramp shifted so its middle shade is the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_ostrich_raw.hex` | New | Raw ostrich flesh, 5 shades: the bison raw ramp shifted so its middle shade is the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_reindeer_cooked.hex` | New | Cooked reindeer flesh, 5 shades: hue 2° to 15°, saturation 0.36 to 0.41, lightness 0.15 to 0.38; middle 9°, 0.36, 0.25; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_reindeer_raw.hex` | New | Raw reindeer flesh, 5 shades: hue 337° to 355°, saturation 0.54 to 0.61, lightness 0.12 to 0.51; middle 345°, 0.58, 0.30; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_rhino_cooked.hex` | New | Cooked white rhinoceros flesh, 5 shades: hue 14° to 26°, saturation 0.28 to 0.33, lightness 0.18 to 0.43; middle 22°, 0.28, 0.30; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_rhino_raw.hex` | New | Raw white rhinoceros flesh, 5 shades: hue 0° to 18°, saturation 0.36 to 0.42, lightness 0.15 to 0.58; middle 8°, 0.40, 0.37; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_seal_cooked.hex` | New | Cooked seal flesh, 5 shades: the bison cooked ramp shifted so its middle shade is the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_seal_raw.hex` | New | Raw seal flesh, 5 shades: the bison raw ramp shifted so its middle shade is the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_venison_cooked.hex` | New | Cooked red deer flesh, 5 shades: hue 5° to 17°, saturation 0.40 to 0.45, lightness 0.16 to 0.41; middle 12°, 0.40, 0.28; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_venison_raw.hex` | New | Raw red deer flesh, 5 shades: hue 340° to 358°, saturation 0.56 to 0.62, lightness 0.12 to 0.54; middle 348°, 0.60, 0.33; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_walrus_cooked.hex` | New | Cooked walrus flesh, 5 shades: hue 5° to 17°, saturation 0.30 to 0.35, lightness 0.12 to 0.32; middle 12°, 0.30, 0.19; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_walrus_raw.hex` | New | Raw walrus flesh, 5 shades: hue 346° to 4°, saturation 0.44 to 0.51, lightness 0.10 to 0.44; middle 354°, 0.49, 0.23; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_woolly_rhino_cooked.hex` | New | Cooked woolly rhinoceros (a guess) flesh, 5 shades: hue 12° to 25°, saturation 0.30 to 0.34, lightness 0.17 to 0.41; middle 20°, 0.30, 0.28; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_woolly_rhino_raw.hex` | New | Raw woolly rhinoceros (a guess) flesh, 5 shades: hue 0° to 16°, saturation 0.38 to 0.44, lightness 0.13 to 0.55; middle 7°, 0.42, 0.34; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_zebra_cooked.hex` | New | Cooked zebra flesh, 5 shades: hue 8° to 21°, saturation 0.38 to 0.43, lightness 0.17 to 0.42; middle 16°, 0.38, 0.29; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_zebra_raw.hex` | New | Raw zebra flesh, 5 shades: hue 346° to 4°, saturation 0.50 to 0.56, lightness 0.15 to 0.58; middle 354°, 0.54, 0.37; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_ibex_raw.hex` | New | Raw alpine ibex flesh, 5 shades: hue 358° to 16°, saturation 0.45 to 0.51, lightness 0.11 to 0.51; middle 6°, 0.48, 0.30; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_ibex_cooked.hex` | New | Cooked alpine ibex flesh, 5 shades: hue 6° to 16°, saturation 0.34 to 0.40, lightness 0.14 to 0.36; middle 12°, 0.34, 0.23; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_chamois_raw.hex` | New | Raw alpine chamois flesh, 5 shades: hue 347° to 5°, saturation 0.51 to 0.56, lightness 0.15 to 0.58; middle 355°, 0.54, 0.37; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_chamois_cooked.hex` | New | Cooked alpine chamois flesh, 5 shades: hue 5° to 18°, saturation 0.44 to 0.49, lightness 0.18 to 0.41; middle 13°, 0.44, 0.28; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_saiga_raw.hex` | New | Raw saiga flesh, 5 shades: hue 356° to 14°, saturation 0.57 to 0.63, lightness 0.21 to 0.64; middle 4°, 0.60, 0.43; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_saiga_cooked.hex` | New | Cooked saiga flesh, 5 shades: hue 15° to 27°, saturation 0.42 to 0.47, lightness 0.20 to 0.45; middle 22°, 0.42, 0.32; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_addax_raw.hex` | New | Raw addax flesh, 5 shades: hue 5° to 23°, saturation 0.53 to 0.58, lightness 0.24 to 0.67; middle 13°, 0.56, 0.46; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_addax_cooked.hex` | New | Cooked addax flesh, 5 shades: hue 20° to 32°, saturation 0.48 to 0.54, lightness 0.22 to 0.48; middle 27°, 0.48, 0.35; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_pork_raw.hex` | New | Raw pig flesh, 5 shades: hue 352° to 11°, saturation 0.65 to 0.72, lightness 0.46 to 0.89; middle 0°, 0.71, 0.68 at the vanilla `porkchop` anchor; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_pork_cooked.hex` | New | Cooked pig flesh, 5 shades: hue 25° to 37°, saturation 0.42 to 0.47, lightness 0.45 to 0.73; middle 32°, 0.42, 0.60; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_boar_raw.hex` | New | Raw wild boar flesh, 5 shades: hue 348° to 6°, saturation 0.42 to 0.48, lightness 0.28 to 0.71; middle 356°, 0.46, 0.50; built from the meat guide's middle shade with `meat_bison_raw` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_boar_cooked.hex` | New | Cooked wild boar flesh, 5 shades: hue 15° to 27°, saturation 0.36 to 0.41, lightness 0.25 to 0.53; middle 22°, 0.36, 0.40; built from the meat guide's middle shade with `meat_bison_cooked` as the template ([meat guide](../../docs/items/meat.md)) |
| `meat_capybara_raw.hex` | New | Raw capybara flesh, 5 shades: hue 347° to 6°, saturation 0.43 to 0.48, lightness 0.39 to 0.82; middle 355°, 0.46, 0.61; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_capybara_cooked.hex` | New | Cooked capybara flesh, 5 shades: hue 23° to 35°, saturation 0.40 to 0.45, lightness 0.36 to 0.62; middle 30°, 0.40, 0.49; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_mutton_raw.hex` | New | Raw sheep flesh, 5 shades: hue 353° to 11°, saturation 0.67 to 0.72, lightness 0.27 to 0.70; middle 1°, 0.70, 0.49 at the vanilla `mutton` anchor; built from the meat guide's estimate with `meat_bison_raw` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_mutton_cooked.hex` | New | Cooked sheep flesh, 5 shades: hue 5° to 17°, saturation 0.45 to 0.50, lightness 0.26 to 0.52; middle 12°, 0.45, 0.39; built from the meat guide's estimate with `meat_bison_cooked` as the template, moved to stay apart from the other chops ([meat guide](../../docs/items/meat.md)) |
| `meat_fat_white.hex` | New | White and cream fat of meat cuts, 5 shades: hue 346° (pinkish shadow) to 46° (warm cream), saturation 0.14 to 0.61, lightness 0.58 to 0.93 |
| `meat_fat_yellow.hex` | New | Yellow fat (grass-fed and wild animals, bear, zebra), 5 shades: hue 25° to 48°, saturation 0.25 to 0.76, lightness 0.48 to 0.90 |
| `meat_fat_blubber.hex` | New | Sea mammal blubber, cream with a pink cast, 5 shades: hue 350° to 36°, saturation 0.20 to 0.66, lightness 0.55 to 0.92 |
| `meat_fat_cooked.hex` | New | Cooked fat of every animal, rendered golden, 5 shades: hue 25° to 45°, saturation 0.45 to 0.65, lightness 0.30 to 0.78 |
| `meat_browning.hex` | New | The crust, grill lines and roasted skin of cooked meat, 5 shades: hue 16° to 28°, saturation 0.45 to 0.60, lightness 0.10 to 0.46; between `cooked_beef` and `cooked_chicken` |
| `meat_bone.hex` | New | Bone ends in meat cuts, 5 shades from cool grey to warm ivory: hue 219° to 51°, saturation 0.06 to 0.46, lightness 0.46 to 0.92 |
| `meat_skin_bird.hex` | New | Raw plucked bird skin, pale yellowish, 5 shades: hue 20° to 48°, saturation 0.30 to 0.69, lightness 0.50 to 0.90 |
| `meat_skin_dark.hex` | New | Dark skin on meat cuts (seal, walrus, orca, shark, beaver tail), near-black to mid grey, 6 shades: hue 225° (cool) to 39° (warm), saturation 0.05 to 0.09, lightness 0.09 to 0.60 |
| `meat_beaver_raw.hex` | New | Raw beaver flesh, dark red, the darkest of the small game, 5 shades: hue 345° to 8°, saturation 0.50 to 0.56, lightness 0.12 to 0.56 ([meat guide](../../docs/items/meat.md)) |
| `meat_beaver_cooked.hex` | New | Cooked beaver flesh, dark brown, 5 shades: hue 4° to 23°, saturation 0.35 to 0.40, lightness 0.09 to 0.46; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
| `meat_crocodile_raw.hex` | New | Raw crocodile flesh, pale pinkish white, between `chicken` and `cod`, 5 shades: hue 8° to 26°, saturation 0.31 to 0.79, lightness 0.45 to 0.94 ([meat guide](../../docs/items/meat.md)) |
| `meat_crocodile_cooked.hex` | New | Cooked crocodile flesh, creamy white, 5 shades: hue 33° to 42°, saturation 0.31 to 0.63, lightness 0.41 to 0.95; hand-built from the meat guide's estimate ([meat guide](../../docs/items/meat.md)) |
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
| `wolf_fur.hex` | New | Dire wolf coat, grizzled grey-brown, 7 shades: hue 270° (cool) to 39° (warm), saturation 0.02 to 0.19, lightness 0.17 to 0.68; between `badger_grey` and `squirrel_grey` |
| `sand_cat_fur.hex` | New | Sand cat coat, pale orange sand, 7 shades: hue 18° (cool) to 38° (warm), saturation 0.24 to 0.62, lightness 0.30 to 0.81; paler and more orange than `lynx_fur` |
| `walrus_skin.hex` | New | Walrus skin, wrinkled cinnamon-brown with a pink cast, 7 shades: hue 352° (cool, darkest) to 27° (warm, lightest), saturation 0.14 to 0.48, lightness 0.17 to 0.69; pinker than `bear_fur`, warmer and lighter than `boar_snout` |
| `tiger_fur.hex` | New | Tiger coat, vivid orange, 7 shades: hue 12° (deep red-brown) to 33° (golden), saturation 0.38 to 0.56, lightness 0.15 to 0.64; between `red_deer_coat` and `squirrel_fur` in saturation |
| `hippo_hide.hex` | New | Common hippopotamus hide, purplish grey-brown, 7 shades: hue 255° (cool violet, darkest) to 25° (warm brown, lightest), saturation 0.09, lightness 0.15 to 0.60; beside `rhino_hide`, cooler and more violet |
| `hippo_pink.hex` | New | Hippopotamus pink skin (creases, belly, round the eyes and ears, inside the mouth), 5 shades: hue 350° to 18°, saturation 0.20 to 0.36, lightness 0.33 to 0.72; duller than `crocodile_tongue` |
| `chick_down.hex` | New | Chick down, olive-yellow to pale lemon, 5 shades: hue 54° to 47°, saturation 0.45 to 0.92, lightness 0.37 to 0.81 |
| `chicken_comb.hex` | New | Chicken comb, wattles and face, 5 shades: hue 352° to 10°, saturation 0.62 to 0.84, lightness 0.23 to 0.61 |
| `sheep_wool.hex` | New | Sheep wool, the layer the game tints with the dye colour, 6 near-neutral shades: hue 228° (cool) to 44° (warm), saturation 0.01 to 0.31 (barely tinted, so dyes stay clean), lightness 0.51 to 0.90 |
| `sheep_skin.hex` | New | Sheep face, ears, legs and shorn skin, pale pinkish beige, 6 shades: hue 354° to 32°, saturation 0.12 to 0.40, lightness 0.31 to 0.84 |
| `fennec_fur.hex` | New | Fennec fox coat, sandy fawn, 7 shades: hue 25° (dark, redder and greyer) to 40° (warm light), saturation 0.29 to 0.69, lightness 0.28 to 0.82; lighter and yellower than `lynx_fur`, less red than `squirrel_fur` |
| `shark_grey.hex` | New | Great white shark back and flanks, 7 shades slate blue-grey to warm grey: hue 218° (cool) to 60° (warm), saturation 0.16 to 0.04, lightness 0.17 to 0.67 |
| `lion_fur.hex` | New | Lion coat, tawny gold, 7 shades: hue 24° (cool, darkest) to 45° (warm, lightest), saturation 0.34 to 0.56, lightness 0.17 to 0.70; more yellow and saturated than `lynx_fur` |
| `polar_fur.hex` | New | Polar bear coat, 7 shades from cool blue-grey shadow to warm cream: hue 222° to 47°, saturation 0.01 to 0.57, lightness 0.49 to 0.91; whiter and warmer at the top than `badger_white` and `eagle_white` |
| `camel_coat.hex` | New | Dromedary coat, sandy tan, 7 shades: hue 18° (cool) to 39° (warm), saturation 0.26 to 0.50, lightness 0.20 to 0.74; browner and less orange than `sand_cat_fur` |
| `parrot_red.hex` | New | Scarlet macaw red, 6 shades: hue 345° (cool crimson) to 14° (warm orange-red), saturation 0.58 to 0.86, lightness 0.17 to 0.60; brighter and more saturated than `capercaillie_red` |
| `parrot_blue.hex` | New | Scarlet macaw flight feathers and tail tip, 5 shades: hue 232° (deep, violet-blue) to 203° (light sky blue), saturation 0.52 to 0.70, lightness 0.16 to 0.60; deeper than `cat_eye_blue` |
| `parrot_green.hex` | New | Military macaw green (parrot's green coat, the blue-and-yellow macaw's crown), 5 shades: hue 160° (cool, blue-green) to 86° (warm, yellow-green), saturation 0.48 to 0.55, lightness 0.14 to 0.51 |
| `pig_skin.hex` | New | Domestic pig skin, pink, 7 shades: hue 338° (cool mauve) to 14° (warm), saturation 0.16 to 0.64, lightness 0.22 to 0.80 |
| `fir_bark.hex` | New | Silver fir bark, grey with a little brown, 6 shades: hue 320° (cool, darkest) to 32° (warm), saturation 0.05 to 0.20, lightness 0.11 to 0.37; greyer than vanilla's spruce bark |
| `fir_wood.hex` | New | Fir end grain, pale yellow-brown, 6 shades: hue 28° to 39°, saturation 0.34 to 0.41, lightness 0.26 to 0.60 |
| `fir_needles.hex` | New | Fir needles, deep blue-green to yellow-green, 6 shades: hue 166° (cool) to 94° (warm), saturation 0.26 to 0.32, lightness 0.10 to 0.37 |
