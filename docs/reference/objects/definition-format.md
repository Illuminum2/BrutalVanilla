# The definition format

What every species file has in common: `version`, `id`, `family`, `shape`,
`parameters`, `materials`, `fallen`. The fields of `parameters` are on the
page of the shape.
Code: `game/objects/src/main/java/brutalvanilla/objects/DefinitionReader.java`, `Fields.java`;
slots in `game/objects/src/main/resources/brutalvanilla/objects/roles.json`.

## Definitions

Every definition has `version` (1), `id` (`namespace:path`), `family`, `shape`,
`parameters`, optional `materials` and, for trees, optional `fallen`. Every field
listed is required unless marked; unknown fields are errors.

`materials` maps the family's slots to roles. Slots are fixed per family in
`roles.json`; a role is any `[a-z][a-z0-9_]*`, so a definition may introduce one.
Missing slots take the default:

| Family | Slot → default role |
|---|---|
| tree | `trunk` → `wood`, `surface` → `bark`, `needles` → `foliage`, `leaves` → `foliage`, `branch` → `branch`, `root` → `root`, `exposed` → `exposed_wood`, `rotten` → `rotten_wood` |
| boulder | `mass` → `bed`, `vein` → `vein`, `inclusion` → `inclusion` |

## A whole definition

`definitions/cacao.json`, a [rainforest tree](rainforest.md). A pair `[a, b]` is
a range the seed draws from; a list of pairs `[[x, y], ...]` is a curve,
straight between its points.

```json
{
  "version": 1,
  "id": "aoa:cacao",
  "family": "tree",
  "shape": "rainforest",
  "parameters": {
    "growth": [
      { "age": 0.00, "height": 1,  "radius": 0 },
      { "age": 0.25, "height": 3,  "radius": 1.2 },
      { "age": 0.65, "height": 8,  "radius": 2.0 },
      { "age": 1.00, "height": 11, "radius": 2.2 }
    ],
    "trunk": {
      "lean": [0, 0.08]
    },
    "crown": {
      "depth": [[0, 0.75], [1, 0.85]],
      "stands": { "open": 1.0, "sheltered_stand": 0.8 },
      "profile": [[0, 0.8], [0.5, 1], [1, 0.6]],
      "dome": 0.8,
      "spread": 0.25,
      "sapling_until": 0.4,
      "asymmetry": [0, 0.25]
    },
    "limbs": {
      "start": 2,
      "tier_spacing": [1, 2],
      "per_tier": [2, 3],
      "reach": [0.7, 1.0],
      "fork_chance": 0.3
    },
    "foliage": { "pad_radius": [1.5, 2.2], "inner_pad": 0, "depth": 5, "ragged": 0.2, "holes": 0.03, "hang": 0 }
  },
  "materials": {
    "trunk": "wood",
    "surface": "bark",
    "leaves": "foliage",
    "branch": "branch",
    "root": "root",
    "exposed": "exposed_wood",
    "rotten": "rotten_wood"
  },
  "fallen": {
    "length": [3, 7],
    "branches": "broken",
    "variants": { "fresh": 0.3, "weathered": 0.45, "decayed": 0.25 },
    "attachments": ["moss", "vines", "shelf_mushrooms"]
  }
}
```

Try a changed file without rebuilding: send it as an inline definition
([the request process](protocol.md)) or start the process with
`--definitions <dir>`.
