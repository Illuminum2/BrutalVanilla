# Common ostrich

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/115

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "common_ostrich"
name = "Common ostrich"
rig = "bird"
tier = "common"
real_animal = "Common ostrich (Struthio camelus)"
habitat = "Savanna and semi-desert"
size = { length = 1.6, height = 2.4, width = 0.9 }   # blocks, standing
neighbours = ["camel", "chicken"]

[forms]
female = "grey-brown plumage"
young = "striped neck, spiky down"
```

## What it does

Walks and pecks in small groups, runs very fast on two toes, kicks forward, fans its wings to threaten.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Common_ostrich>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
