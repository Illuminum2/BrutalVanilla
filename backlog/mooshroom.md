# Mooshroom

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/169

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "mooshroom"
name = "Mooshroom"
rig = "quadruped"
tier = "common"
real_animal = "None: vanilla's mushroom-grown cow, built on cattle (Bos taurus)"
habitat = "Mushroom fields"
size = { length = 2, height = 1.4, width = 0.7 }   # blocks, standing
neighbours = ["mooshroom", "cow"]

[forms]
young = "calf with long legs, a short body, no horns and small button mushrooms"

[coats]
brown = "brown coat with brown mushrooms; after a lightning strike, as in vanilla"
```

## What it does

A rework of vanilla's mooshroom (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla mooshroom in the pack and gets our forms, coats and layered animations. The main model is the red one with red mushrooms, as in vanilla. Not a real animal: it is our cattle with mushrooms growing from the back and head, so it starts from the cattle's build script and keeps its proportions, gaits and gestures. Grazes on mycelium in small herds, walks slowly with the head nodding, lies down to chew the cud. Calm near a player. It must still be shorn into a cow as in vanilla: the mushrooms are parts of their own that can be taken away, leaving the cattle model.

Animations wanted, in order of importance: walk, idle, run, graze, sleep, chew, tail_swish.

## References

- <https://minecraft.wiki/w/Mooshroom>
- <https://en.wikipedia.org/wiki/Cattle>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
