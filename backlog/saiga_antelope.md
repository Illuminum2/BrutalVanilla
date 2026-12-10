# Saiga antelope

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/112

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "saiga_antelope"
name = "Saiga antelope"
rig = "quadruped"
tier = "common"
real_animal = "Saiga antelope (Saiga tatarica)"
habitat = "Dry steppe and semi-desert"
size = { length = 1.3, height = 0.75, width = 0.4 }   # blocks, standing
neighbours = ["goat", "sheep"]

[forms]
female = "no horns"
young = "no horns, short nose"

[coats]
winter = "thick near-white coat"
```

## What it does

Large nervous herds; trots with the head low, the swollen nose hanging, sprints and leaps when alarmed.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Saiga_antelope>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
