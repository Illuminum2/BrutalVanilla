# Steak

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/198

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_steak"
name = "Steak"
what = "Steak of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["beef", "cooked_beef"]
parts = ["icon"]
```

## Cut

A thick boneless slab off the loin, seen at vanilla beef's angle: the cut face towards the viewer, a fat rim along one edge, a few texels of marbling where the animal has fat.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| cattle | `beef` (vanilla id, redrawn) | `cooked_beef` | bright cherry red, the vanilla beef red | 2°, 0.60, 0.44 | warm mid brown | 22°, 0.42, 0.33 | cream white, a clear rim and light marbling |
| bison | `bison_steak` | `cooked_bison_steak` | darker and leaner than beef, deep red | 358°, 0.58, 0.37 | dark brown | 18°, 0.40, 0.28 | thin, slightly yellow |
| musk_ox | `musk_ox_steak` | `cooked_musk_ox_steak` | dark red with a brown cast | 4°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.27 | thick, cream |
| moose | `moose_steak` | `cooked_moose_steak` | dark purple-red, very lean | 350°, 0.56, 0.33 | dark grey-brown | 14°, 0.34, 0.27 | almost none |
| red_deer | `venison_steak` | `cooked_venison_steak` | deep burgundy | 348°, 0.60, 0.33 | dark brown with a red core | 12°, 0.40, 0.28 | almost none |
| reindeer | `reindeer_steak` | `cooked_reindeer_steak` | the darkest of the deer, fine-grained burgundy | 345°, 0.58, 0.30 | very dark brown | 10°, 0.36, 0.25 | thin, white |
| reticulated_giraffe | `giraffe_steak` | `cooked_giraffe_steak` | dark red, coarse | 0°, 0.52, 0.36 | dark brown | 16°, 0.38, 0.28 | thin, yellow |
| plains_zebra | `zebra_steak` | `cooked_zebra_steak` | dark red with a sweet purple cast | 354°, 0.54, 0.37 | dark brown | 16°, 0.38, 0.29 | clearly yellow |
| common_hippopotamus | `hippo_steak` | `cooked_hippo_steak` | paler rose red, between pork and beef | 4°, 0.46, 0.50 | light grey-brown | 24°, 0.32, 0.42 | very thick, white |
| african_bush_elephant | `elephant_steak` | `cooked_elephant_steak` | dull dark red-brown, coarse-grained | 6°, 0.42, 0.36 | dark grey-brown | 20°, 0.30, 0.29 | little, yellowish |
| woolly_mammoth | `mammoth_steak` | `cooked_mammoth_steak` | as elephant, darker and a little redder (a guess from elephant and bison; nobody knows) | 4°, 0.46, 0.33 | dark grey-brown | 18°, 0.32, 0.27 | thick, cream |
| white_rhinoceros | `rhino_steak` | `cooked_rhino_steak` | dull dark red-brown | 8°, 0.40, 0.37 | grey-brown | 22°, 0.28, 0.30 | little, cream |
| woolly_rhinoceros | `woolly_rhino_steak` | `cooked_woolly_rhino_steak` | as rhino, darker (a guess from the white rhinoceros) | 6°, 0.42, 0.34 | dark grey-brown | 20°, 0.30, 0.28 | thick, cream |
| bear | `bear_steak` | `cooked_bear_steak` | dark red | 358°, 0.54, 0.35 | dark brown | 16°, 0.38, 0.27 | very thick, yellowish white |
| common_ostrich | `ostrich_steak` | `cooked_ostrich_steak` | beef red, no marbling | 0°, 0.60, 0.40 | mid brown | 20°, 0.40, 0.31 | none |
| grey_seal | `seal_steak` | `cooked_seal_steak` | near-black red, the darkest meat of the set | 352°, 0.50, 0.20 | black-brown | 12°, 0.30, 0.17 | very thick blubber, cream with a pink cast |
| walrus | `walrus_steak` | `cooked_walrus_steak` | near-black red, a little lighter than seal | 354°, 0.48, 0.23 | black-brown | 12°, 0.30, 0.19 | very thick blubber, cream with a pink cast |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
