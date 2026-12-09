# Reindeer

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/101

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "reindeer"
name = "Reindeer"
rig = "quadruped"
tier = "common"
real_animal = "Reindeer (Rangifer tarandus)"
habitat = "Tundra and open northern forests"
size = { length = 2, height = 1.2, width = 0.6 }   # blocks, standing
neighbours = ["horse", "goat"]

[forms]
female = "smaller, thinner antlers"
young = "no antlers, plain brown"

[coats]
winter = "paler, thicker coat"
```

## What it does

Herds that walk long distances, graze lichen by scraping snow with a hoof, flee together.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Reindeer>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
