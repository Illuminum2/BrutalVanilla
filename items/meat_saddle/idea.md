# Small game

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/203

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_saddle"
name = "Small game"
what = "Small game of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["rabbit", "cooked_rabbit"]
parts = ["icon"]
```

## Cut

The skinned back half of a small animal with both hind legs, at vanilla rabbit's angle.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| european_rabbit | `rabbit` (vanilla id, redrawn) | `cooked_rabbit` | pale pink, the vanilla rabbit pink | 12°, 0.50, 0.72 | pale golden tan | 30°, 0.44, 0.60 | almost none |
| alpine_marmot | `marmot` | `cooked_marmot` | medium dark red | 2°, 0.46, 0.44 | brown | 20°, 0.36, 0.34 | very thick, yellowish (it fattens for winter) |
| eurasian_beaver | `beaver` | `cooked_beaver` | dark red | 356°, 0.52, 0.36 | dark brown | 16°, 0.36, 0.28 | the tail is almost all pale fat under dark skin |
| red_squirrel | `squirrel` | `cooked_squirrel` | pink-red | 6°, 0.44, 0.56 | light brown | 26°, 0.38, 0.46 | almost none |
| three_banded_armadillo | `armadillo` | `cooked_armadillo` | pale pink, like pork | 4°, 0.48, 0.68 | pale tan | 30°, 0.38, 0.60 | thin, white |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
