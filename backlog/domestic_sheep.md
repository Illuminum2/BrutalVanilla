# Domestic sheep

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/135

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "domestic_sheep"
name = "Domestic sheep"
rig = "quadruped"
tier = "common"
real_animal = "Domestic sheep (Ovis aries)"
habitat = "Pastures and hill meadows"
size = { length = 1.2, height = 0.9, width = 0.5 }   # blocks, standing
neighbours = ["sheep", "goat"]

[forms]
male = "the ram, with curled horns and a heavier neck"
young = "lamb with long legs and short wool"

[coats]
dark = "black or dark brown wool; any flock, rare"
```

## What it does

A rework of vanilla's sheep (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla sheep in the pack and gets our forms, coats and layered animations. Grazes in flocks that keep close together, walks with small quick steps, bunches up and runs when one is alarmed, lies down with the legs folded under. It must still be shorn and dyed as in vanilla: the wool is a layer of its own over a shorn body, and the dye colours are the game's tint on that layer, not coats.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Sheep>
- <https://minecraft.wiki/w/Sheep>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
