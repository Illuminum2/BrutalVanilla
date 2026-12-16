# Chop

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/202

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_chop"
name = "Chop"
what = "Chop of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["porkchop", "cooked_porkchop"]
parts = ["icon"]
```

## Cut

A rib chop: the eye of meat, a curved rib bone along one side and a rind of fat on the other, at vanilla porkchop's angle.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| alpine_ibex | `ibex_chop` | `cooked_ibex_chop` | dark red-brown | 2°, 0.52, 0.35 | dark brown | 18°, 0.38, 0.28 | thin, white |
| alpine_chamois | `chamois_chop` | `cooked_chamois_chop` | dark red, a little lighter than ibex | 0°, 0.54, 0.37 | dark brown | 18°, 0.38, 0.29 | thin, white |
| saiga_antelope | `saiga_chop` | `cooked_saiga_chop` | medium red | 4°, 0.54, 0.41 | mid brown | 20°, 0.40, 0.32 | thin, cream |
| addax | `addax_chop` | `cooked_addax_chop` | medium red, slightly orange | 6°, 0.54, 0.42 | mid brown | 22°, 0.40, 0.33 | thin, cream |
| domestic_pig | `porkchop` (vanilla id, redrawn) | `cooked_porkchop` | pale pink, the vanilla porkchop pink | 358°, 0.55, 0.70 | pale tan | 30°, 0.40, 0.62 | thick, white |
| wild_boar | `boar_chop` | `cooked_boar_chop` | darker red-pink than pork | 356°, 0.46, 0.50 | brown-tan | 22°, 0.36, 0.40 | thin, white |
| capybara | `capybara_chop` | `cooked_capybara_chop` | pink-red, like dark pork | 2°, 0.46, 0.56 | tan | 26°, 0.36, 0.48 | thin, white |
| domestic_sheep | `mutton_chop` | `cooked_mutton_chop` | red-pink, the vanilla mutton red | 0°, 0.56, 0.50 | mid brown | 20°, 0.40, 0.36 | thick, white |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
