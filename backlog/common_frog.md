# Common frog

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/173

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "common_frog"
name = "Common frog"
rig = "quadruped"
tier = "ambient"
real_animal = "Common frog (Rana temporaria)"
habitat = "Swamps, ponds and wet ground"
size = { length = 0.45, height = 0.3, width = 0.4 }   # blocks, standing
neighbours = ["frog", "slime"]

[forms]
young = "the tadpole, a round body with a flat tail and no legs, swimming only"

[coats]
warm = "pale grey-white skin; warm swamps and jungle, as vanilla's warm frog"
cold = "green skin; cold places, as vanilla's cold frog"
```

## What it does

A rework of vanilla's frog (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla frog in the pack and gets our forms, coats and layered animations. The main coat is the orange-brown one of vanilla's temperate frog. Sits squat with the hind legs folded, the throat pulsing; hops in single leaps with the hind legs stretching out behind, swims with frog kicks, croaks with the throat sac swelling, shoots its tongue out at small prey. Leaps away from a player into the water. The tadpole replaces vanilla's tadpole and is this mob's young form.

Animations wanted, in order of importance: walk (a short hop), run (the long leap), swim, idle, croak, tongue (the tongue shot out and back), sleep.

## References

- <https://en.wikipedia.org/wiki/Common_frog>
- <https://minecraft.wiki/w/Frog>
- <https://minecraft.wiki/w/Tadpole>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
