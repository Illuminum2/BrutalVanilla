# Blubber

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/210

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_blubber"
name = "Blubber"
what = "Blubber of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["porkchop", "slime_ball"]
parts = ["icon"]
```

## Cut

A block cut through the skin: a thin dark skin layer on top, a thick pale layer of fat, a thin strip of dark meat below.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| grey_seal | `seal_blubber` | `cooked_seal_blubber` | near-black red, the darkest meat of the set | 352°, 0.50, 0.20 | black-brown | 12°, 0.30, 0.17 | very thick blubber, cream with a pink cast |
| walrus | `walrus_blubber` | `cooked_walrus_blubber` | near-black red, a little lighter than seal | 354°, 0.48, 0.23 | black-brown | 12°, 0.30, 0.19 | very thick blubber, cream with a pink cast |
| orca | `orca_blubber` | `cooked_orca_blubber` | (blubber only: black skin, a thick pale layer) | 20°, 0.50, 0.84 | golden, shrunken | 36°, 0.55, 0.62 | the blubber itself, cream |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
