# Bison

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/4

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "bison"
name = "Bison"
rig = "quadruped"
tier = "signature"
real_animal = "European bison (Bison bonasus)"
habitat = "Open grassland and the edges of old forests"
size = { length = 2.6, height = 1.8, width = 1.0 }   # blocks, standing
neighbours = ["cow", "ravager"]

[variants]
winter = "Thicker, longer mane and beard, frost-pale tips"
calf = "Reddish, no hump yet, no mane"
```

## What it does

A massive grazer in herds: huge shoulder hump, low-carried head with short curved horns, a shaggy mane and beard of hanging planes on the front half, a smooth small rear. Walks slowly and heavily, wallows in dust, and when a herd is threatened the animals face outward and one charges.

Animations wanted, in order of importance: walk, idle, graze, wallow (rolls its shoulders in the dust), charge.

## References

- <https://en.wikipedia.org/wiki/European_bison>
- <https://commons.wikimedia.org/wiki/Category:Bison_bonasus> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
