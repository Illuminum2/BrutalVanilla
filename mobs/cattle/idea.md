# Cattle

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/134

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "cattle"
name = "Cattle"
rig = "quadruped"
tier = "common"
real_animal = "Cattle (Bos taurus)"
habitat = "Pastures and meadows near farms"
size = { length = 2, height = 1.4, width = 0.7 }   # blocks, standing
neighbours = ["cow", "sheep"]

[forms]
male = "the bull, with a heavier neck and shoulders, thicker horns and no udder"
young = "calf with long legs, a short body and no horns"

[coats]
dark = "black coat; any pasture"
spotted = "white with black patches; temperate pastures"
highland = "shaggy red-brown coat with longer horns; cold hills"
```

## What it does

A rework of vanilla's cow (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla cow in the pack and gets our forms, coats and layered animations. The main model is the cow, as in vanilla. Grazes in small herds, walks slowly with the head nodding, lies down to chew the cud, swishes its tail at flies, trots off heavily when hurt. Calm near a player.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep, chew, tail_swish.

## References

- <https://en.wikipedia.org/wiki/Cattle>
- <https://minecraft.wiki/w/Cow>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
