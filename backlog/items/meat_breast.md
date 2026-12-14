# Breast

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/207

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_breast"
name = "Breast"
what = "Breast of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["chicken", "beef"]
parts = ["icon"]
```

## Cut

A boneless teardrop-shaped breast, cut face up; a strip of skin on one edge for birds that have it on the plate.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| western_capercaillie | `capercaillie_breast` | `cooked_capercaillie_breast` | dark red breast, much darker than chicken | 352°, 0.46, 0.36 | dark brown | 16°, 0.36, 0.30 | thin, yellow |
| common_ostrich | `ostrich_breast` | `cooked_ostrich_breast` | beef red, no marbling | 0°, 0.60, 0.40 | mid brown | 20°, 0.40, 0.31 | none |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
