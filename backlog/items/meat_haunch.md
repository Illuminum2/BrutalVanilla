# Haunch

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/200

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_haunch"
name = "Haunch"
what = "Haunch of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["mutton", "cooked_mutton"]
parts = ["icon"]
```

## Cut

A hind leg on the bone: one big rounded muscle that tapers to a bare bone end at the lower left, at vanilla mutton's angle.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| bison | `bison_haunch` | `cooked_bison_haunch` | darker and leaner than beef, deep red | 358°, 0.58, 0.37 | dark brown | 18°, 0.40, 0.28 | thin, slightly yellow |
| musk_ox | `musk_ox_haunch` | `cooked_musk_ox_haunch` | dark red with a brown cast | 4°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.27 | thick, cream |
| moose | `moose_haunch` | `cooked_moose_haunch` | dark purple-red, very lean | 350°, 0.56, 0.33 | dark grey-brown | 14°, 0.34, 0.27 | almost none |
| red_deer | `venison_haunch` | `cooked_venison_haunch` | deep burgundy | 348°, 0.60, 0.33 | dark brown with a red core | 12°, 0.40, 0.28 | almost none |
| reindeer | `reindeer_haunch` | `cooked_reindeer_haunch` | the darkest of the deer, fine-grained burgundy | 345°, 0.58, 0.30 | very dark brown | 10°, 0.36, 0.25 | thin, white |
| alpine_ibex | `ibex_haunch` | `cooked_ibex_haunch` | dark red-brown | 2°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.28 | thin, white |
| alpine_chamois | `chamois_haunch` | `cooked_chamois_haunch` | dark red, a little lighter than ibex | 0°, 0.54, 0.37 | dark brown | 18°, 0.38, 0.29 | thin, white |
| saiga_antelope | `saiga_haunch` | `cooked_saiga_haunch` | medium red | 4°, 0.54, 0.41 | mid brown | 20°, 0.40, 0.32 | thin, cream |
| addax | `addax_haunch` | `cooked_addax_haunch` | medium red, slightly orange | 6°, 0.54, 0.42 | mid brown | 22°, 0.40, 0.33 | thin, cream |
| reticulated_giraffe | `giraffe_haunch` | `cooked_giraffe_haunch` | dark red, coarse | 0°, 0.52, 0.36 | dark brown | 16°, 0.38, 0.28 | thin, yellow |
| plains_zebra | `zebra_haunch` | `cooked_zebra_haunch` | dark red with a sweet purple cast | 354°, 0.54, 0.37 | dark brown | 16°, 0.38, 0.29 | clearly yellow |
| common_hippopotamus | `hippo_haunch` | `cooked_hippo_haunch` | paler rose red, between pork and beef | 4°, 0.46, 0.50 | light grey-brown | 24°, 0.32, 0.42 | very thick, white |
| african_bush_elephant | `elephant_haunch` | `cooked_elephant_haunch` | dull dark red-brown, coarse-grained | 6°, 0.42, 0.36 | dark grey-brown | 20°, 0.30, 0.29 | little, yellowish |
| woolly_mammoth | `mammoth_haunch` | `cooked_mammoth_haunch` | as elephant, darker and a little redder (a guess from elephant and bison; nobody knows) | 4°, 0.46, 0.33 | dark grey-brown | 18°, 0.32, 0.27 | thick, cream |
| white_rhinoceros | `rhino_haunch` | `cooked_rhino_haunch` | dull dark red-brown | 8°, 0.40, 0.37 | grey-brown | 22°, 0.28, 0.30 | little, cream |
| woolly_rhinoceros | `woolly_rhino_haunch` | `cooked_woolly_rhino_haunch` | as rhino, darker (a guess from the white rhinoceros) | 6°, 0.42, 0.34 | dark grey-brown | 20°, 0.30, 0.28 | thick, cream |
| domestic_pig | `pork_haunch` | `cooked_pork_haunch` | pale pink, the vanilla porkchop pink | 358°, 0.55, 0.70 | pale tan | 30°, 0.40, 0.62 | thick, white |
| wild_boar | `boar_haunch` | `cooked_boar_haunch` | darker red-pink than pork | 356°, 0.46, 0.50 | brown-tan | 22°, 0.36, 0.40 | thin, white |
| bear | `bear_haunch` | `cooked_bear_haunch` | dark red | 358°, 0.54, 0.35 | dark brown | 16°, 0.38, 0.27 | very thick, yellowish white |
| capybara | `capybara_haunch` | `cooked_capybara_haunch` | pink-red, like dark pork | 2°, 0.46, 0.56 | tan | 26°, 0.36, 0.48 | thin, white |
| domestic_sheep | `mutton` (vanilla id, redrawn) | `cooked_mutton` | red-pink, the vanilla mutton red | 0°, 0.56, 0.50 | mid brown | 20°, 0.40, 0.36 | thick, white |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
