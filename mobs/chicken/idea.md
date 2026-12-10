# Chicken

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/136

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "chicken"
name = "Chicken"
rig = "bird"
tier = "common"
real_animal = "Chicken (Gallus gallus domesticus)"
habitat = "Farmyards and village edges"
size = { length = 0.5, height = 0.6, width = 0.3 }   # blocks, standing
neighbours = ["chicken", "parrot"]

[forms]
male = "the rooster, with a large comb and wattles and long curved tail feathers"
young = "chick, a round ball of yellow down with a short beak"

[coats]
dark = "brown plumage; warm land"
spotted = "speckled grey and white; cold land"
```

## What it does

A rework of vanilla's chicken (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla chicken in the pack and gets our forms, coats and layered animations. The main model is the white hen, as in vanilla. Walks with the head bobbing, scratches and pecks at the ground, flutters its wings to slow a fall, settles down to lay an egg and roosts with the head tucked in. The rooster crows. Runs from danger in short bursts.

Animations wanted, in order of importance: walk, idle, run, eat_ground, sleep, flutter, lay_egg.

## References

- <https://en.wikipedia.org/wiki/Chicken>
- <https://minecraft.wiki/w/Chicken>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
