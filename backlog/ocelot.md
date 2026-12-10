# Ocelot

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/170

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "ocelot"
name = "Ocelot"
rig = "quadruped"
tier = "common"
real_animal = "Ocelot (Leopardus pardalis)"
habitat = "Jungle and dense wet forest"
size = { length = 1, height = 0.55, width = 0.35 }   # blocks, standing
neighbours = ["ocelot", "cat"]

[forms]
young = "kitten with a large head, big paws and blurred markings"
```

## What it does

A rework of vanilla's ocelot (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla ocelot in the pack and gets our forms, coats and layered animations. Larger and longer in the leg than the domestic cat, with a rounder head, rounded ears with a pale spot on the back, and a coat of dark-edged blotches drawn into chains along the flanks. Out at dusk and at night: walks low and silent with the tail held down, freezes with one paw lifted, stalks and pounces on chickens, climbs and rests on a branch. Keeps away from a player and bolts when they move fast; comes closer to one who holds fish and stays still. Starts from the domestic cat's build script.

Animations wanted, in order of importance: walk, idle, run, stalk, pounce, sleep, sniff, ear_flick.

## References

- <https://en.wikipedia.org/wiki/Ocelot>
- <https://minecraft.wiki/w/Ocelot>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
