# Donkey

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/165

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "donkey"
name = "Donkey"
rig = "quadruped"
tier = "common"
real_animal = "Donkey (Equus asinus)"
habitat = "Dry grassland, savanna and meadows"
size = { length = 1.9, height = 1.4, width = 0.6 }   # blocks, standing
neighbours = ["donkey", "horse"]

[forms]
young = "foal with long legs, a short body and a fluffy coat"

[coats]
dark = "dark brown coat; any place it lives"
pale = "light grey to white coat; dry places"
```

## What it does

A rework of vanilla's donkey (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla donkey in the pack and gets our forms, coats and layered animations. The main coat is the grey-brown one with the pale muzzle and belly and the dark cross on the back. Smaller than the horse, with a large head, very long ears, an upright stiff mane and a tufted tail. Walks with short steady steps, plants its feet and refuses, brays with the neck stretched and the ears back, turns its long ears one at a time, rolls in dust. Wary of a player until tamed. It must still be tamed, saddled and ridden and carry a chest as in vanilla: saddle and chest are layers of their own. Starts from the horse's build script.

Animations wanted, in order of importance: walk, idle, run, graze, sleep, ear_flick, tail_swish, bray (neck stretched, head pumping, ears back).

## References

- <https://en.wikipedia.org/wiki/Donkey>
- <https://minecraft.wiki/w/Donkey>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
