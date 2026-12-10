# Sand cat

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/138

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "sand_cat"
name = "Sand cat"
rig = "quadruped"
tier = "common"
real_animal = "Sand cat (Felis margarita)"
habitat = "Sand and stone desert: dunes and dry flats with sparse scrub"
size = { length = 0.7, height = 0.4, width = 0.3 }   # blocks, standing
neighbours = ["cat", "fox"]

[forms]
young = "kitten with a large head and darker markings"

[coats]
winter = "thicker, longer and greyer coat; cold desert nights and the cool season"
```

## What it does

A small pale cat with a broad flat head and large ears set low and wide. Out at night: walks low and fast with the belly near the sand, stops and listens with the head down, digs prey out of the sand and digs a burrow to rest in by day. Crouches flat and still when a player comes near, then bolts. Starts from the domestic cat's build script.

Animations wanted, in order of importance: walk, idle, run, stalk, dig, sleep.

## References

- <https://en.wikipedia.org/wiki/Sand_cat>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
