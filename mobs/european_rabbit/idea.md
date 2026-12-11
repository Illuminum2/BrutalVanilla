# European rabbit

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/168

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "european_rabbit"
name = "European rabbit"
rig = "quadruped"
tier = "common"
real_animal = "European rabbit (Oryctolagus cuniculus)"
habitat = "Meadows, flower fields, woodland edges, deserts and snowy plains"
size = { length = 0.5, height = 0.4, width = 0.3 }   # blocks, standing
neighbours = ["rabbit", "fox", "chicken"]

[forms]
young = "kit with a round body, a large head and short ears"

[coats]
dark = "black coat; any place it lives"
snow = "white coat; snowy places"
spotted = "white with black patches; any place it lives"
gold = "sandy golden coat; deserts"
salt = "grey flecked coat; any place it lives"
```

## What it does

A rework of vanilla's rabbit (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla rabbit in the pack and gets our forms, coats and layered animations. The main coat is the brown one. Hops in short bounds with the hind legs together, sits up on its haunches with the ears turning, nibbles at the ground with the nose twitching, washes its face with the forepaws, thumps a hind foot and bolts in a zigzag when a player comes near, showing the white tail.

Animations wanted, in order of importance: walk (a slow hop), run, idle, graze, lookout, sleep, ear_flick, sniff, thump (a hind foot stamped as an alarm).

## References

- <https://en.wikipedia.org/wiki/European_rabbit>
- <https://minecraft.wiki/w/Rabbit>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
