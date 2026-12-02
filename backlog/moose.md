# Moose

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/12

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "moose"
name = "Moose"
rig = "quadruped"
tier = "signature"
real_animal = "Moose (Alces alces)"
habitat = "Cold wet forests, lake shores and bogs"
size = { length = 2.7, height = 2.1, width = 0.9 }   # blocks, standing
neighbours = ["horse", "camel"]

[variants]
bull = "Shovel antlers, heavier neck"
cow = "No antlers, lighter build"
```

## What it does

The tallest animal of the cold forests: very long legs, a shoulder hump, a long drooping nose and a hanging flap of skin under the throat (a flat plane). Bulls carry broad shovel antlers of angled planes. Walks slowly with a high, deliberate step, wades in shallow water and feeds with its head under the surface. Ignores a player at a distance; close up it lays its ears back, then charges.

Animations wanted, in order of importance: walk, idle, feed (head down into water or shrubs), warn (ears back, head low), charge.

## References

- <https://en.wikipedia.org/wiki/Moose>
- <https://commons.wikimedia.org/wiki/Category:Alces_alces> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
