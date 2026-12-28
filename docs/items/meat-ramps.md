# Meat ramps

Which colours each animal's flesh has, raw and cooked, and what they are anchored to.

## Where the colour comes from

The project's current call, which the owner may change: a flesh colour
is chosen by the rules below and by eye against reference photos of the
real meat. The photos are looked at, never sampled or measured, as a
mob's concept image is never sampled ([using AI](../../CONTRIBUTING.md#using-ai)).
Each ramp is placed relative to the vanilla anchors: darker for large,
active and wild animals; pale for pork, rabbit and poultry; near-black
for sea mammals. An extinct animal's colour is a named guess from a
living relative.

**The values in the table below are estimates**, from the meat cut
issues (#198 to #210), not measurements. When an animal's ramps are
built, its row gets the built middle shades.

## The anchors

The vanilla meats are the anchors: `beef`, `porkchop`, `mutton`,
`chicken`, `rabbit`, `cod`, `salmon` and their `cooked_` ramps in
[the palettes](../../style/palettes/README.md), each the shades of the
vanilla item texture (a vanilla ramp, as the
[style guide](../../style/style-guide.md#textures) allows; the textures
themselves are never copied). Vanilla's flesh is more saturated than
the estimates in the table: raw beef's most used shade is `ad1d17`
(2°, 0.77, 0.38). Build a ramp at the anchor's saturation and keep the
estimate's place relative to its anchor row (bison: darker and a little
less saturated than cattle).

## The flesh ramps

Per animal `meat_<meat>_raw` and `meat_<meat>_cooked` in
`style/palettes/`, about five shades each, built the vanilla way
(darker shades cooler, highlights warmer), with a row each in the
palettes README. `<meat>` is the prefix of the animal's items. The
reworked vanilla animals have such ramps too, built at their anchor,
so every cut of cattle matches the redrawn `beef`.

Middle shades are hue, saturation, lightness (HSL). Kind is the cook
rule ([cooked from raw](meat.md#cooked-from-raw)). Fat names the shared ramp.

| Mob | Meat | Kind | Raw flesh | Raw mid | Cooked flesh | Cooked mid | Fat | Why it sits there |
|---|---|---|---|---|---|---|---|---|
| cattle | beef | red | bright cherry red | 2°, 0.60, 0.44 | warm mid brown | 22°, 0.42, 0.33 | white (cream, rim and marbling) | The `beef` anchor itself |
| bison | bison | red | deep red, darker and leaner than beef | **built** 358°, 0.60, 0.35 | dark brown | **built** 17°, 0.38, 0.26 | yellow (thin) | Wild and active: darker and a little less saturated than beef |
| musk_ox | musk_ox | red | dark red, a brown cast | 4°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.27 | white (thick, cream) | Wild: darker than beef, browner than bison |
| moose | moose | red | dark purple-red, very lean | 350°, 0.56, 0.33 | dark grey-brown | 14°, 0.34, 0.27 | white (almost none) | Wild deer: darker than beef, hue towards purple |
| red_deer | venison | red | deep burgundy | 348°, 0.60, 0.33 | dark brown, red core | 12°, 0.40, 0.28 | white (almost none) | Wild deer: darker than beef, burgundy |
| reindeer | reindeer | red | the darkest deer, fine burgundy | 345°, 0.58, 0.30 | very dark brown | 10°, 0.36, 0.25 | white (thin) | Darker than red deer |
| alpine_ibex | ibex | red | dark red-brown | **built** 6°, 0.48, 0.30 | dark brown | **built** 12°, 0.34, 0.23 | white (thin) | Wild climber: darker than mutton |
| alpine_chamois | chamois | red | dark red, lighter than ibex | **built** 355°, 0.54, 0.37 | dark brown | **built** 13°, 0.44, 0.28 | white (thin) | A step lighter than ibex |
| saiga_antelope | saiga | red | medium red | **built** 4°, 0.60, 0.43 | mid brown | **built** 22°, 0.42, 0.32 | white (thin, cream) | Between mutton and beef |
| addax | addax | red | medium red, slightly orange | **built** 13°, 0.56, 0.46 | mid brown | **built** 27°, 0.48, 0.35 | white (thin, cream) | As saiga, warmer |
| reticulated_giraffe | giraffe | red | dark red, coarse | 0°, 0.52, 0.36 | dark brown | 16°, 0.38, 0.28 | yellow (thin) | Large wild grazer: darker than beef |
| plains_zebra | zebra | red | dark red, a purple cast | 354°, 0.54, 0.37 | dark brown | 16°, 0.38, 0.29 | yellow (clearly) | Horse-like meat: darker than beef, cooler hue |
| common_hippopotamus | hippo | red | paler rose red | 4°, 0.46, 0.50 | light grey-brown | 24°, 0.32, 0.42 | white (very thick) | Between `porkchop` and `beef` |
| african_bush_elephant | elephant | red | dull dark red-brown, coarse | 6°, 0.42, 0.36 | dark grey-brown | 20°, 0.30, 0.29 | yellow (little) | Large: darker and duller than beef |
| woolly_mammoth | mammoth | red | as elephant, darker and redder | 4°, 0.46, 0.33 | dark grey-brown | 18°, 0.32, 0.27 | white (thick, cream) | **A guess** from elephant and bison; extinct |
| white_rhinoceros | rhino | red | dull dark red-brown | 8°, 0.40, 0.37 | grey-brown | 22°, 0.28, 0.30 | white (little, cream) | As elephant, a little lighter |
| woolly_rhinoceros | woolly_rhino | red | as rhino, darker | 6°, 0.42, 0.34 | dark grey-brown | 20°, 0.30, 0.28 | white (thick, cream) | **A guess** from the white rhinoceros; extinct |
| domestic_pig | pork | white | pale pink | 358°, 0.55, 0.70 | pale tan | 30°, 0.40, 0.62 | white (thick) | The `porkchop` anchor itself |
| wild_boar | boar | red | darker red-pink than pork | 356°, 0.46, 0.50 | brown-tan | 22°, 0.36, 0.40 | white (thin) | Wild: between pork and beef |
| bear | bear | red | dark red | 358°, 0.54, 0.35 | dark brown | 16°, 0.38, 0.27 | yellow (very thick) | Large and wild: darker than beef |
| capybara | capybara | white | pink-red, like dark pork | **built** 355°, 0.46, 0.61 | tan | **built** 30°, 0.40, 0.49 | white (thin) | A step darker than pork |
| domestic_sheep | mutton | red | red-pink | **built** 1°, 0.70, 0.49 | mid brown | **built** 12°, 0.45, 0.39 | white (thick) | The `mutton` anchor itself |
| european_rabbit | rabbit | white | pale pink | **built** 12°, 0.52, 0.72 | pale golden tan | **built** 28°, 0.50, 0.58 | white (almost none) | The `rabbit` anchor itself |
| alpine_marmot | marmot | red | medium dark red | **built** 2°, 0.52, 0.42 | brown | **built** 20°, 0.40, 0.33 | yellow (very thick, winter fat) | Wild rodent: much darker than rabbit |
| eurasian_beaver | beaver | red | dark red | **built** 356°, 0.56, 0.32 | dark brown | **built** 15°, 0.38, 0.27 | white (the tail is almost all fat; dark skin from `meat_skin_dark`) | Dark like other wild game, far from rabbit |
| red_squirrel | squirrel | white | pink-red | **built** 6°, 0.48, 0.55 | light brown | **built** 25°, 0.42, 0.46 | white (almost none) | Darker than rabbit |
| three_banded_armadillo | armadillo | white | pale pink, like pork | **built** 4°, 0.52, 0.66 | pale tan | **built** 30°, 0.36, 0.62 | white (thin) | Next to `porkchop` |
| chicken | chicken | white | peach pink | **built** 16°, 0.56, 0.72 | golden brown | **built** 30°, 0.54, 0.50 | yellow (under the skin; the whole bird's skin takes the flesh ramp) | The `chicken` anchor itself |
| western_capercaillie | capercaillie | red | dark red breast | **built** 348°, 0.52, 0.29 | dark brown | **built** 11°, 0.40, 0.21 | yellow (thin) | Wild game bird: much darker than chicken |
| common_ostrich | ostrich | red | beef red, no marbling | 0°, 0.60, 0.40 | mid brown | 20°, 0.40, 0.31 | none | A red-meat bird: next to beef, not chicken |
| heron | heron | red | dark red-brown | **built** 7°, 0.46, 0.40 | mid brown | **built** 22°, 0.43, 0.34 | yellow (thin) | Wild bird: darker and duller than chicken |
| european_herring_gull | gull | red | dark red-brown, greyer | **built** 0°, 0.29, 0.43 | grey-brown | **built** 25°, 0.19, 0.37 | yellow (thin) | A little greyer than heron |
| northern_pike | pike | white | translucent white, a pink cast | 16°, 0.40, 0.86 | opaque white | 40°, 0.30, 0.90 | none (skin from `pike_scale`) | Paler than `cod`, white fish |
| great_white_shark | shark | white | pale pink-grey | 8°, 0.30, 0.80 | off-white | 36°, 0.24, 0.86 | none (grey skin `meat_skin_dark`) | Greyer than pike |
| grey_seal | seal | dark | near-black red, the darkest | 352°, 0.50, 0.20 | black-brown | 12°, 0.30, 0.17 | blubber | Sea mammal: near-black, far below beef |
| walrus | walrus | dark | near-black red, lighter than seal | 354°, 0.48, 0.23 | black-brown | 12°, 0.30, 0.19 | blubber | A step lighter than seal |
| orca | orca | white | its ramp is the blubber, cream | 20°, 0.50, 0.84 | golden, shrunken | 36°, 0.55, 0.62 | blubber (skin `meat_skin_dark`) | Blubber only: pale like fat |
| crocodile | crocodile | white | pale pinkish white, like chicken | **built** 16°, 0.48, 0.80 | creamy white | **built** 40°, 0.42, 0.80 | white (little; skin from `crocodile_scales`) | Next to `chicken` |

## Shared ramps

| Ramp | For |
|---|---|
| `meat_fat_white` | White and cream fat: rims, marbling, rind |
| `meat_fat_yellow` | Yellow fat: grass-fed and wild animals, birds under the skin |
| `meat_fat_blubber` | Sea mammal blubber, cream with a pink cast |
| `meat_fat_cooked` | Every cooked fat, rendered golden |
| `meat_browning` | Crust, grill lines and roasted bird skin on cooked meat |
| `meat_bone` | Bone ends, rib tips and the marrow ring of a shank |
| `meat_skin_bird` | Raw plucked bird skin |
| `meat_skin_dark` | Dark skin: seal, walrus, orca, shark, beaver tail |

Fish and crocodile skin take the mob's own ramp (`pike_scale`,
`crocodile_scales`).
