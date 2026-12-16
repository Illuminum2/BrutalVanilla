# Whole bird

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/205

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_bird"
name = "Whole bird"
what = "Whole bird of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["chicken", "cooked_chicken"]
parts = ["icon"]
```

## Cut

A whole plucked bird, legs up, at vanilla chicken's angle; the skin is a role of its own.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| chicken | `chicken` (vanilla id, redrawn) | `cooked_chicken` | pale pink-cream with yellowish skin, the vanilla chicken colour | 18°, 0.55, 0.78 | golden brown | 32°, 0.55, 0.52 | yellow, under the skin |
| western_capercaillie | `capercaillie` | `cooked_capercaillie` | dark red breast, much darker than chicken | 352°, 0.46, 0.36 | dark brown | 16°, 0.36, 0.30 | thin, yellow |
| heron | `heron` | `cooked_heron` | dark red-brown | 356°, 0.40, 0.36 | dark grey-brown | 16°, 0.30, 0.30 | thin, yellow |
| european_herring_gull | `gull` | `cooked_gull` | dark red-brown, a little greyer than heron | 354°, 0.36, 0.35 | dark grey-brown | 16°, 0.28, 0.30 | thin, yellow |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
