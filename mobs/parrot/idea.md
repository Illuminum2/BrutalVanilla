# Parrot

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/171

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "parrot"
name = "Parrot"
rig = "bird"
tier = "common"
real_animal = "Scarlet macaw (Ara macao), the main coat; vanilla's other colours follow other parrots"
habitat = "Jungle canopy and forest edges"
size = { length = 0.5, height = 0.6, width = 0.3 }   # blocks, standing
neighbours = ["parrot", "chicken"]

[coats]
blue = "deep blue plumage with yellow around the eye and bill, after the hyacinth macaw; jungle"
green = "green plumage with red on the wing, after the military macaw; jungle"
cyan = "blue above and yellow below, after the blue-and-yellow macaw; jungle"
grey = "grey plumage with a yellow face and crest, after the cockatiel; jungle"
```

## What it does

A rework of vanilla's parrot (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla parrot in the pack and gets our forms, coats and layered animations. The main coat is the red one. A hooked bill, a long tail and a short neck. Flies with fast shallow wing beats and lands with the tail spread, climbs and sidles along a branch using its bill, bobs its head, preens, holds a seed in one foot to eat it, sits on a tamed player's shoulder and dances to music. Curious about a player, flies off when chased.

Animations wanted, in order of importance: walk, fly, take_off, land, idle, eat_held, preen, sleep, dance (bobbing and swaying to a jukebox), perch (the pose on a shoulder).

## References

- <https://en.wikipedia.org/wiki/Scarlet_macaw>
- <https://en.wikipedia.org/wiki/Macaw>
- <https://minecraft.wiki/w/Parrot>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
