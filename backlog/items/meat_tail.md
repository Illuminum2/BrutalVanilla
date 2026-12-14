# Tail

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/204

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_tail"
name = "Tail"
what = "Tail of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["rabbit", "cod"]
parts = ["icon"]
```

## Cut

A section of tail tapering to one end: the cut face with the flesh at the thick end, the animal's skin on the outside.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| eurasian_beaver | `beaver_tail` | `cooked_beaver_tail` | dark red | 356°, 0.52, 0.36 | dark brown | 16°, 0.36, 0.28 | the tail is almost all pale fat under dark skin |
| crocodile | `crocodile_tail` | `cooked_crocodile_tail` | pale pinkish white, like chicken | 14°, 0.42, 0.80 | white | 38°, 0.30, 0.88 | little, white; olive skin from the mob's crocodile_scales ramp |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
