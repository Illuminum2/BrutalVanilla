# Shank

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/201

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "meat_shank"
name = "Shank"
what = "Shank of meat, raw and cooked, one member per animal that has this cut: food dropped by the animal, cooked on a fire or in a furnace"
neighbours = ["beef", "bone"]
parts = ["icon"]
```

## Cut

A cross-cut slice of the lower leg: a round disc with the marrow bone as a pale ring in the middle, meat around it and a thin rim of fat or skin.

Flesh only: no plate, no garnish, no dish. The raw and the cooked member of an animal share the silhouette; cooked swaps the flesh and fat ramps and may add a few texels of browning or grill lines.

## Members

One row is two items, raw and cooked. Each animal's flesh colour is given in words and as the middle shade of its ramp (hue, saturation, lightness); the ramps themselves (`meat_<meat>_raw`, `meat_<meat>_cooked`, about 5 shades each, built the vanilla way and calibrated against the vanilla meats) are made in the icon stage and shared by all cuts of that animal.

| Animal (mob id) | Raw item | Cooked item | Raw flesh | Raw mid shade (HSL) | Cooked flesh | Cooked mid shade (HSL) | Fat, skin |
|---|---|---|---|---|---|---|---|
| cattle | `beef_shank` | `cooked_beef_shank` | bright cherry red, the vanilla beef red | 2°, 0.60, 0.44 | warm mid brown | 22°, 0.42, 0.33 | cream white, a clear rim and light marbling |
| bison | `bison_shank` | `cooked_bison_shank` | darker and leaner than beef, deep red | 358°, 0.58, 0.37 | dark brown | 18°, 0.40, 0.28 | thin, slightly yellow |
| moose | `moose_shank` | `cooked_moose_shank` | dark purple-red, very lean | 350°, 0.56, 0.33 | dark grey-brown | 14°, 0.34, 0.27 | almost none |
| reticulated_giraffe | `giraffe_shank` | `cooked_giraffe_shank` | dark red, coarse | 0°, 0.52, 0.36 | dark brown | 16°, 0.38, 0.28 | thin, yellow |
| common_hippopotamus | `hippo_shank` | `cooked_hippo_shank` | paler rose red, between pork and beef | 4°, 0.46, 0.50 | light grey-brown | 24°, 0.32, 0.42 | very thick, white |
| african_bush_elephant | `elephant_shank` | `cooked_elephant_shank` | dull dark red-brown, coarse-grained | 6°, 0.42, 0.36 | dark grey-brown | 20°, 0.30, 0.29 | little, yellowish |
| woolly_mammoth | `mammoth_shank` | `cooked_mammoth_shank` | as elephant, darker and a little redder (a guess from elephant and bison; nobody knows) | 4°, 0.46, 0.33 | dark grey-brown | 18°, 0.32, 0.27 | thick, cream |
| white_rhinoceros | `rhino_shank` | `cooked_rhino_shank` | dull dark red-brown | 8°, 0.40, 0.37 | grey-brown | 22°, 0.28, 0.30 | little, cream |
| woolly_rhinoceros | `woolly_rhino_shank` | `cooked_woolly_rhino_shank` | as rhino, darker (a guess from the white rhinoceros) | 6°, 0.42, 0.34 | dark grey-brown | 20°, 0.30, 0.28 | thick, cream |

## What it is

One drawing for the cut; each member swaps the flesh, cooked-flesh and fat ramps of its animal, so an animal's meat has the same colour in every cut it has. Roles: flesh, fat, bone, and skin where the cut shows it. The colours above are starting estimates from what the real meat looks like (darker for large, active and wild animals; pale for pork, rabbit and poultry; near-black for sea mammals), not measured and not sampled from photos; the guide of #196 settles how they are fixed. Members with a vanilla id replace vanilla's sprite: drawn from scratch, close to vanilla's silhouette.

Which animal has which cut is in the drops table (#197). The preview and the review page must label every sprite with its cut and its animal's flesh ramp (#195).

## References

- <https://minecraft.wiki/w/Food>
- <https://en.wikipedia.org/wiki/Cut_of_meat>
