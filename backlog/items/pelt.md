# Pelt

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/211

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "pelt"
name = "Pelt"
what = "A flat fur pelt taken from a furred animal: the material for warm clothing and bedding"
neighbours = ["leather", "rabbit_hide"]
parts = ["icon"]
```

## Drawing

A flat stretched pelt seen from the fur side, the four leg flaps and the neck showing, at vanilla leather's size and angle.

## Members

| Animal (mob id) | Item | Colour |
|---|---|---|
| bear | `bear_pelt` | the mob's main coat ramps |
| polar_bear | `polar_bear_pelt` | the mob's main coat ramps |
| grey_wolf | `grey_wolf_pelt` | the mob's main coat ramps |
| dire_wolf | `dire_wolf_pelt` | the mob's main coat ramps |
| eurasian_lynx | `eurasian_lynx_pelt` | the mob's main coat ramps; needs a pattern of its own: faint spots |
| lion | `lion_pelt` | the mob's main coat ramps |
| tiger | `tiger_pelt` | the mob's main coat ramps; needs a pattern of its own: stripes |
| sabre_toothed_tiger | `sabre_toothed_tiger_pelt` | the mob's main coat ramps |
| spotted_hyena | `spotted_hyena_pelt` | the mob's main coat ramps; needs a pattern of its own: spots |
| badger | `badger_pelt` | the mob's main coat ramps; needs a pattern of its own: grizzled, no pattern |
| eurasian_beaver | `eurasian_beaver_pelt` | the mob's main coat ramps |
| alpine_marmot | `alpine_marmot_pelt` | the mob's main coat ramps |
| red_squirrel | `red_squirrel_pelt` | the mob's main coat ramps |
| striped_skunk | `striped_skunk_pelt` | the mob's main coat ramps; needs a pattern of its own: the white stripe |
| eurasian_otter | `eurasian_otter_pelt` | the mob's main coat ramps |
| musk_ox | `musk_ox_pelt` | the mob's main coat ramps |
| bison | `bison_pelt` | the mob's main coat ramps |
| reindeer | `reindeer_pelt` | the mob's main coat ramps |
| red_deer | `red_deer_pelt` | the mob's main coat ramps |
| moose | `moose_pelt` | the mob's main coat ramps |
| woolly_mammoth | `woolly_mammoth_pelt` | the mob's main coat ramps |
| woolly_rhinoceros | `woolly_rhinoceros_pelt` | the mob's main coat ramps |
| grey_seal | `grey_seal_pelt` | the mob's main coat ramps |
| plains_zebra | `plains_zebra_pelt` | the mob's main coat ramps; needs a pattern of its own: stripes |
| reticulated_giraffe | `reticulated_giraffe_pelt` | the mob's main coat ramps; needs a pattern of its own: net pattern |

## What it is

One drawing; each member takes the fur colours from the ramps its mob already has, so no new ramps are needed. Only the main coat for now. Patterned pelts need an overlay on the family's drawing, which the pipeline cannot do yet (#194). Which animal drops what is in the drops table (#197).

## References

- <https://minecraft.wiki/w/Leather>
