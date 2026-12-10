# Lion

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/106

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "lion"
name = "Lion"
rig = "quadruped"
tier = "signature"
real_animal = "Lion (Panthera leo)"
habitat = "Savanna and dry grassland"
size = { length = 2, height = 1.2, width = 0.7 }   # blocks, standing
neighbours = ["ocelot", "wolf"]

[forms]
female = "no mane, lighter build"
old = "dark full mane, scarred"
young = "spotted cub"
```

## What it does

Prides resting in shade by day; lionesses stalk and rush prey together, the male roars and guards.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Lion>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
