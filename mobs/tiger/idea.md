# Tiger

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/111

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "tiger"
name = "Tiger"
rig = "quadruped"
tier = "signature"
real_animal = "Tiger (Panthera tigris)"
habitat = "Dense forest, jungle and tall grass near water"
size = { length = 2.5, height = 1, width = 0.6 }   # blocks, standing
neighbours = ["ocelot", "panda"]

[forms]
old = "heavier, scarred, paler"
young = "big-pawed cub"

[coats]
pale = "white coat with dark stripes; rare"
snow = "paler and thicker; cold forests"
```

## What it does

Solitary; stalks low through cover, rushes and pounces, swims readily, marks trees.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Tiger>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
