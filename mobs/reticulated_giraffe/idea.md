# Reticulated giraffe

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/108

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "reticulated_giraffe"
name = "Reticulated giraffe"
rig = "quadruped"
tier = "signature"
real_animal = "Reticulated giraffe (Giraffa reticulata)"
habitat = "Dry savanna with acacia trees"
size = { length = 3, height = 5, width = 0.9 }   # blocks, standing
neighbours = ["camel", "llama"]

[forms]
old = "darker patches, bald worn horns"
young = "short neck, tufted horns"
```

## What it does

Browses treetops, walks with a slow pacing gait, splays the forelegs to drink, gallops in long strides.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Reticulated_giraffe>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
