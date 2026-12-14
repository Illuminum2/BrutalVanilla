# Orca

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/141

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "orca"
name = "Orca"
rig = "fish"
tier = "signature"
real_animal = "Orca (Orcinus orca)"
habitat = "Open sea and cold coasts"
size = { length = 6.5, height = 1.6, width = 1.5 }   # blocks, standing
neighbours = ["dolphin", "squid"]

[forms]
female = "shorter, curved dorsal fin and a smaller body"
young = "calf with a small fin and yellowish instead of white patches"
```

## What it does

The main model is the male with its tall straight dorsal fin. Travels in pods that surface together to breathe with a blow, rises upright to look around (spyhop), breaches and slaps its tail, and hunts seals and fish together. Curious about a player's boat. Its fluke lies flat and beats up and down, while the fish rig's tail fin stands upright and beats sideways: if the rig cannot carry that, open a New rig issue before the model.

Animations wanted, in order of importance: swim, surface, breach, spyhop, tail_slap.

## References

- <https://en.wikipedia.org/wiki/Orca>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
