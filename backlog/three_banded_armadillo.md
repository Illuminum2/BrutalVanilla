# Three-banded armadillo

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/172

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "three_banded_armadillo"
name = "Three-banded armadillo"
rig = "quadruped"
tier = "common"
real_animal = "Brazilian three-banded armadillo (Tolypeutes tricinctus)"
habitat = "Savanna and dry badlands with scrub"
size = { length = 0.7, height = 0.5, width = 0.45 }   # blocks, standing
neighbours = ["armadillo", "rabbit"]

[forms]
young = "pup with a soft pale shell and a short snout"
```

## What it does

A rework of vanilla's armadillo (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla armadillo in the pack and gets our forms, coats and layered animations. A domed shell in bands, a narrow head with a plate on top, small ears and a short armoured tail. Walks on the tips of its front claws with quick small steps, noses and digs in the ground for insects, stops and peeks around; when a player runs near or something threatens it, it rolls into a closed ball, peeks out after a while and unrolls. It must still drop a scute when brushed, as in vanilla.

Animations wanted, in order of importance: walk, idle, run, roll_up (tucking into a ball, the ball held, a peek, unrolling), dig, sniff, sleep.

## References

- <https://en.wikipedia.org/wiki/Brazilian_three-banded_armadillo>
- <https://minecraft.wiki/w/Armadillo>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
