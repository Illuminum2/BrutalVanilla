# Meat

How a meat item is drawn and coloured: what it shows, the cuts, which
animal has which cut, raw against cooked, and where each animal's flesh
colour comes from. It adds to [the layout](layout.md) and
[icons](icons.md) and holds for items only.

## What a meat item shows

One cut of flesh, with bone, fat or skin where the cut has it. No plate,
no garnish, no dish, and nothing prepared beyond cooking: a steak is a
slab of meat, not a meal.

Each cut is one drawing, a family whose members are the animals that
have that cut ([families](layout.md#the-item-card-itemtoml)). Its roles
are `flesh`, `fat`, `bone` and, where the cut shows it, `skin`. A
member swaps the ramps of its animal, so an animal's meat has the same
colour in every cut it has.

The reworked vanilla animals keep the vanilla item ids (`beef`,
`porkchop`, `mutton`, `chicken`, `rabbit` and their cooked ids), so
vanilla recipes keep working. Their sprites are drawn from scratch,
close to vanilla's silhouette.

## The cuts

| Cut | Family id | Part of the animal | How it is drawn |
|---|---|---|---|
| Steak | `meat_steak` | Loin | A thick boneless slab at vanilla beef's angle: the cut face towards the viewer, a fat rim along one edge, a few texels of marbling where the animal has fat |
| Ribs | `meat_ribs` | Rib rack | Three or four rib bone ends along the upper edge, meat between and below them, slightly curved |
| Haunch | `meat_haunch` | Hind leg | One big rounded muscle tapering to a bare bone end at the lower left, at vanilla mutton's angle |
| Shank | `meat_shank` | Lower leg, cross-cut | A round disc with the marrow bone as a pale ring in the middle, meat around it, a thin rim of fat or skin |
| Chop | `meat_chop` | Rib chop | The eye of meat, a curved rib bone along one side and a rind of fat on the other, at vanilla porkchop's angle |
| Small game | `meat_saddle` | Back half with both hind legs | The skinned back half of a small animal, at vanilla rabbit's angle |
| Tail | `meat_tail` | Tail | A section tapering to one end: the cut face at the thick end, the animal's skin outside |
| Whole bird | `meat_bird` | The whole plucked bird | Legs up, at vanilla chicken's angle; the skin is a role of its own |
| Drumstick | `meat_drumstick` | One leg of a bird | The rounded thigh and the bare bone end |
| Breast | `meat_breast` | Bird breast | A boneless teardrop, cut face up; a strip of skin on one edge for birds that have it |
| Fish fillet | `meat_fillet` | One side of a fish | Flesh side up, flake lines across it, a strip of skin along one edge |
| Fish cutlet | `meat_cutlet` | Cross-section of a large fish | A horseshoe of flesh around the backbone, a rim of skin outside |
| Blubber | `meat_blubber` | A block through the skin | A thin dark skin layer on top, a thick pale layer of fat, a thin strip of dark meat below |

## Which animal has which cut

By size: the largest animals have four cuts (steak, ribs, haunch,
shank), large ones three, medium ones two, small ones one. Pure
predators and riding or tamed animals have none. The table is the drops
proposal of 2026-12-10 (issue #197); a change to it is decided there
first.

| Mob | Meat cuts (each raw and cooked) |
|---|---|
| cattle | steak, ribs, shank |
| bison | steak, ribs, haunch, shank |
| musk_ox | steak, ribs, haunch |
| moose | steak, ribs, haunch, shank |
| red_deer | steak, ribs, haunch |
| reindeer | steak, ribs, haunch |
| alpine_ibex | chop, haunch |
| alpine_chamois | chop, haunch |
| saiga_antelope | chop, haunch |
| addax | chop, haunch |
| reticulated_giraffe | steak, ribs, haunch, shank |
| plains_zebra | steak, ribs, haunch |
| common_hippopotamus | steak, ribs, haunch, shank |
| african_bush_elephant | steak, ribs, haunch, shank |
| woolly_mammoth | steak, ribs, haunch, shank |
| white_rhinoceros | steak, ribs, haunch, shank |
| woolly_rhinoceros | steak, ribs, haunch, shank |
| domestic_pig | chop, ribs, haunch |
| wild_boar | chop, ribs, haunch |
| bear | steak, ribs, haunch |
| capybara | chop, haunch |
| domestic_sheep | haunch, chop |
| european_rabbit | small game |
| alpine_marmot | small game |
| eurasian_beaver | small game, tail |
| red_squirrel | small game |
| three_banded_armadillo | small game |
| chicken | whole bird, drumstick |
| western_capercaillie | whole bird, breast |
| common_ostrich | drumstick, breast, steak |
| heron | whole bird |
| european_herring_gull | whole bird |
| northern_pike | fillet, cutlet |
| great_white_shark | fillet, cutlet |
| grey_seal | steak, blubber |
| walrus | steak, ribs, blubber |
| orca | blubber |
| crocodile | tail |

No meat: polar_bear, grey_wolf, dire_wolf, eurasian_lynx, lion, tiger,
sabre_toothed_tiger, spotted_hyena, badger, striped_skunk,
eurasian_otter, golden_eagle, griffon_vulture, parrot, horse, donkey,
mule, dromedary, green_sea_turtle; and the mobs with no drops at all.

## Raw and cooked

The raw and the cooked member of an animal share the silhouette.
Cooked swaps the flesh and fat ramps and may add a few texels of
browning or grill lines from `meat_browning`; bone and skin keep their
ramps, except a bird's skin, which roasts to `meat_browning`.

- **Raw reads wet:** saturated flesh, clear pale fat, a highlight or
  two on the cut face.
- **Cooked reads matt:** browner, less saturated flesh, darker edges
  where the crust is, golden fat, no wet highlight.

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
rule (below). Fat names the shared ramp.

| Mob | Meat | Kind | Raw flesh | Raw mid | Cooked flesh | Cooked mid | Fat | Why it sits there |
|---|---|---|---|---|---|---|---|---|
| cattle | beef | red | bright cherry red | 2°, 0.60, 0.44 | warm mid brown | 22°, 0.42, 0.33 | white (cream, rim and marbling) | The `beef` anchor itself |
| bison | bison | red | deep red, darker and leaner than beef | **built** 358°, 0.60, 0.35 | dark brown | **built** 17°, 0.38, 0.26 | yellow (thin) | Wild and active: darker and a little less saturated than beef |
| musk_ox | musk_ox | red | dark red, a brown cast | 4°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.27 | white (thick, cream) | Wild: darker than beef, browner than bison |
| moose | moose | red | dark purple-red, very lean | 350°, 0.56, 0.33 | dark grey-brown | 14°, 0.34, 0.27 | white (almost none) | Wild deer: darker than beef, hue towards purple |
| red_deer | venison | red | deep burgundy | 348°, 0.60, 0.33 | dark brown, red core | 12°, 0.40, 0.28 | white (almost none) | Wild deer: darker than beef, burgundy |
| reindeer | reindeer | red | the darkest deer, fine burgundy | 345°, 0.58, 0.30 | very dark brown | 10°, 0.36, 0.25 | white (thin) | Darker than red deer |
| alpine_ibex | ibex | red | dark red-brown | 2°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.28 | white (thin) | Wild climber: darker than mutton |
| alpine_chamois | chamois | red | dark red, lighter than ibex | 0°, 0.54, 0.37 | dark brown | 18°, 0.38, 0.29 | white (thin) | A step lighter than ibex |
| saiga_antelope | saiga | red | medium red | 4°, 0.54, 0.41 | mid brown | 20°, 0.40, 0.32 | white (thin, cream) | Between mutton and beef |
| addax | addax | red | medium red, slightly orange | 6°, 0.54, 0.42 | mid brown | 22°, 0.40, 0.33 | white (thin, cream) | As saiga, warmer |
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
| capybara | capybara | white | pink-red, like dark pork | 2°, 0.46, 0.56 | tan | 26°, 0.36, 0.48 | white (thin) | A step darker than pork |
| domestic_sheep | mutton | red | red-pink | 0°, 0.56, 0.50 | mid brown | 20°, 0.40, 0.36 | white (thick) | The `mutton` anchor itself |
| european_rabbit | rabbit | white | pale pink | 12°, 0.50, 0.72 | pale golden tan | 30°, 0.44, 0.60 | white (almost none) | The `rabbit` anchor itself |
| alpine_marmot | marmot | red | medium dark red | 2°, 0.46, 0.44 | brown | 20°, 0.36, 0.34 | yellow (very thick, winter fat) | Wild rodent: much darker than rabbit |
| eurasian_beaver | beaver | red | dark red | 356°, 0.52, 0.36 | dark brown | 16°, 0.36, 0.28 | white (the tail is almost all fat; dark skin from `meat_skin_dark`) | Dark like other wild game, far from rabbit |
| red_squirrel | squirrel | white | pink-red | 6°, 0.44, 0.56 | light brown | 26°, 0.38, 0.46 | white (almost none) | Darker than rabbit |
| three_banded_armadillo | armadillo | white | pale pink, like pork | 4°, 0.48, 0.68 | pale tan | 30°, 0.38, 0.60 | white (thin) | Next to `porkchop` |
| chicken | chicken | white | pale pink-cream, yellowish skin | 18°, 0.55, 0.78 | golden brown | 32°, 0.55, 0.52 | yellow (under the skin; skin `meat_skin_bird`) | The `chicken` anchor itself |
| western_capercaillie | capercaillie | red | dark red breast | 352°, 0.46, 0.36 | dark brown | 16°, 0.36, 0.30 | yellow (thin) | Wild game bird: much darker than chicken |
| common_ostrich | ostrich | red | beef red, no marbling | 0°, 0.60, 0.40 | mid brown | 20°, 0.40, 0.31 | none | A red-meat bird: next to beef, not chicken |
| heron | heron | red | dark red-brown | 356°, 0.40, 0.36 | dark grey-brown | 16°, 0.30, 0.30 | yellow (thin) | Wild bird: darker and duller than chicken |
| european_herring_gull | gull | red | dark red-brown, greyer | 354°, 0.36, 0.35 | dark grey-brown | 16°, 0.28, 0.30 | yellow (thin) | A little greyer than heron |
| northern_pike | pike | white | translucent white, a pink cast | 16°, 0.40, 0.86 | opaque white | 40°, 0.30, 0.90 | none (skin from `pike_scale`) | Paler than `cod`, white fish |
| great_white_shark | shark | white | pale pink-grey | 8°, 0.30, 0.80 | off-white | 36°, 0.24, 0.86 | none (grey skin `meat_skin_dark`) | Greyer than pike |
| grey_seal | seal | dark | near-black red, the darkest | 352°, 0.50, 0.20 | black-brown | 12°, 0.30, 0.17 | blubber | Sea mammal: near-black, far below beef |
| walrus | walrus | dark | near-black red, lighter than seal | 354°, 0.48, 0.23 | black-brown | 12°, 0.30, 0.19 | blubber | A step lighter than seal |
| orca | orca | white | its ramp is the blubber, cream | 20°, 0.50, 0.84 | golden, shrunken | 36°, 0.55, 0.62 | blubber (skin `meat_skin_dark`) | Blubber only: pale like fat |
| crocodile | crocodile | white | pale pinkish white, like chicken | 14°, 0.42, 0.80 | white | 38°, 0.30, 0.88 | white (little; skin from `crocodile_scales`) | Next to `chicken` |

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

## Cooked from raw

Cooking changes each shade of the raw ramp by its kind:

- **Red meat:** the hue moves towards brown (about 18°), the
  saturation drops, the shade gets darker.
- **White meat** (raw middle shade at lightness 0.55 or more: pork,
  poultry, rabbit, fish): the pink goes out (less saturated) and the
  hue warms towards tan (about 40°); the lightness stays, and the
  darker crust comes from `meat_browning`.
- **Near-black sea mammal meat:** the hue moves towards brown and the
  shade stays near-black.

The rule is calibrated on the anchors: cooking vanilla's `beef` by it
lands near `cooked_beef`. `cook` proposes the cooked ramp from the raw
one; adjust the result by hand against the cooked anchor and the
table's cooked middle shade:

```sh
python tools/assets.py cook meat_bison_raw                # print the proposal, shade by shade
python tools/assets.py cook meat_bison_raw --write        # write style/palettes/meat_bison_cooked.hex
python tools/assets.py cook meat_pork_raw --kind white    # white meat; --kind dark for seal and walrus
```

`--write` refuses to replace a ramp that exists.
