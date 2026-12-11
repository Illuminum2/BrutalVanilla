# Plains zebra

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/107

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "plains_zebra"
name = "Plains zebra"
rig = "quadruped"
tier = "common"
real_animal = "Plains zebra (Equus quagga)"
habitat = "Savanna and open grassland"
size = { length = 2.3, height = 1.4, width = 0.6 }   # blocks, standing
neighbours = ["horse", "donkey"]

[forms]
young = "brown stripes, fuzzy coat"
```

## What it does

Herds grazing with wildebeest-like wariness; one always watches, all bolt together and kick.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Plains_zebra>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
