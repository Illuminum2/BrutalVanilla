# Musk ox

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/102

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "musk_ox"
name = "Musk ox"
rig = "quadruped"
tier = "common"
real_animal = "Musk ox (Ovibos moschatus)"
habitat = "Arctic tundra"
size = { length = 2.2, height = 1.3, width = 0.9 }   # blocks, standing
neighbours = ["cow", "ravager"]

[forms]
young = "no horn boss, short coat"
```

## What it does

Small herds; grazes slowly, forms a defensive ring around the young when threatened, charges.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Musk_ox>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
