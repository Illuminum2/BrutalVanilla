# Green sea turtle

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/174

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "green_sea_turtle"
name = "Green sea turtle"
rig = "quadruped"
tier = "common"
real_animal = "Green sea turtle (Chelonia mydas)"
habitat = "Warm seas and the sandy beaches it nests on"
size = { length = 1.3, height = 0.4, width = 1.1 }   # blocks, standing
neighbours = ["turtle", "dolphin"]

[forms]
young = "hatchling with a large head, large flippers and a dark shell"
```

## What it does

A rework of vanilla's turtle (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla turtle in the pack and gets our forms, coats and layered animations. A low heart-shaped shell, long front flippers and short hind ones; the four flippers are the rig's legs. In water it flies with slow strokes of the front flippers, the hind ones steering, and comes up to breathe; on land it hauls itself forward on its flippers, both sides together, and rests between pulls. Digs a pit in the sand with the hind flippers and lays eggs on its home beach, as in vanilla. Unafraid of a player.

Animations wanted, in order of importance: swim, walk (the haul over sand), idle, dig (hind flippers scooping sand), graze (on seagrass), sleep.

## References

- <https://en.wikipedia.org/wiki/Green_sea_turtle>
- <https://minecraft.wiki/w/Turtle>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
