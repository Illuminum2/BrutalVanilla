# Grey wolf

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/133

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "grey_wolf"
name = "Grey wolf"
rig = "quadruped"
tier = "signature"
real_animal = "Grey wolf (Canis lupus)"
habitat = "Forests, taiga and open hills, in packs"
size = { length = 1.3, height = 0.85, width = 0.4 }   # blocks, standing
neighbours = ["wolf", "fox"]

[forms]
old = "grey muzzle, heavier head and neck, scarred"
young = "pup with a short muzzle, round ears and big paws"

[coats]
black = "near-black coat; dense forest"
snow = "white and thicker; snowy tundra"
rusty = "reddish coat; warm dry land"
winter = "thicker and greyer; the cold season"
```

## What it does

A rework of vanilla's wolf (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla wolf in the pack and gets our forms, coats and layered animations. Lives and hunts in packs: trots for long stretches with the head level, lopes and sprints after prey, sits, lies with the head on its paws, howls with the head thrown back and shakes its coat dry. Wary of a player, bold in a pack. This mob is the base the coyote and the dire wolf start from.

Animations wanted, in order of importance: walk, idle, run, sit, sleep, howl, shake.

## References

- <https://en.wikipedia.org/wiki/Wolf>
- <https://minecraft.wiki/w/Wolf>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
