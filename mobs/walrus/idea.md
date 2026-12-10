# Walrus

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/103

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "walrus"
name = "Walrus"
rig = "quadruped"
tier = "signature"
real_animal = "Walrus (Odobenus rosmarus)"
habitat = "Arctic coasts and sea ice"
size = { length = 3, height = 1.2, width = 1.4 }   # blocks, standing
neighbours = ["polar_bear", "turtle"]

[forms]
female = "shorter, thinner tusks"
young = "no tusks, darker"
```

## What it does

Hauls out in groups on ice and beaches, swims and dives for clams, threatens with its tusks.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Walrus>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
