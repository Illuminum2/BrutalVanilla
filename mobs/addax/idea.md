# Addax

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/140

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "addax"
name = "Addax"
rig = "quadruped"
tier = "common"
real_animal = "Addax (Addax nasomaculatus)"
habitat = "Sand desert and dune fields"
size = { length = 1.6, height = 1.1, width = 0.5 }   # blocks, standing
neighbours = ["camel", "goat"]

[forms]
young = "calf, sandy brown, without horns"

[coats]
winter = "grey-brown coat with white legs and rump; the cool season"
```

## What it does

A white desert antelope with long, loosely twisted horns in both sexes, a brown tuft on the forehead and broad hooves for sand. Small herds walk slowly over the dunes in a line, rest in the shade or in hollows through the heat and graze in the cool hours. Slow for an antelope: it trots away from a player early and rarely sprints.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Addax>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
