# Polar bear

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/137

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "polar_bear"
name = "Polar bear"
rig = "quadruped"
tier = "signature"
real_animal = "Polar bear (Ursus maritimus)"
habitat = "Sea ice, snowy coasts and tundra"
size = { length = 2.4, height = 1.4, width = 0.9 }   # blocks, standing
neighbours = ["polar_bear", "wolf"]

[forms]
old = "heavier, scarred muzzle, yellowed coat"
young = "cub with a round head, short muzzle and short legs"
```

## What it does

A rework of vanilla's polar bear (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla polar bear in the pack and gets our forms, coats and layered animations. Longer in the neck and narrower in the head than our brown bear. Walks with a slow rolling gait and the head low, swims with the forepaws and only the head above water, rears up on its hind legs to look or to threaten, waits at the water's edge for prey. Leaves a player alone unless a cub is near.

Animations wanted, in order of importance: walk, idle, run, swim, rear_up, sleep, eat_ground.

## References

- <https://en.wikipedia.org/wiki/Polar_bear>
- <https://minecraft.wiki/w/Polar_Bear>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
