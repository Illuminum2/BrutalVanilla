# Grey seal

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/104

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "grey_seal"
name = "Grey seal"
rig = "quadruped"
tier = "common"
real_animal = "Grey seal (Halichoerus grypus)"
habitat = "Cold rocky coasts and beaches"
size = { length = 2.2, height = 0.7, width = 0.7 }   # blocks, standing
neighbours = ["dolphin", "turtle"]

[forms]
female = "smaller, paler with dark blotches"
young = "white pup"
```

## What it does

Rests on rocks, shuffles on land, swims fast and curious around boats, dives for fish.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Grey_seal>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
