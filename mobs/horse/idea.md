# Horse

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/164

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "horse"
name = "Horse"
rig = "quadruped"
tier = "signature"
real_animal = "Horse (Equus caballus)"
habitat = "Open grassland, plains and pastures"
size = { length = 2.2, height = 1.6, width = 0.7 }   # blocks, standing
neighbours = ["horse", "donkey", "cow"]

[forms]
young = "foal with very long legs, a short body, a short brush of a mane and tail"

[coats]
pale = "white coat; any grassland"
creamy = "cream to palomino coat; any grassland"
brown = "brown coat with a darker mane; any grassland"
dark = "dark brown to black coat; any grassland"
grey = "grey coat, dappled on the flanks; any grassland"
```

## What it does

A rework of vanilla's horse (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla horse in the pack and gets our forms, coats and layered animations. The main coat is the chestnut. Walks with the head nodding, trots and gallops with the mane and tail streaming, grazes with one foreleg forward, swishes its tail, flicks its ears, rears and kicks out when an untamed one throws a rider, sleeps standing or lying with the legs folded. Wary of a player until tamed. It must still be tamed, saddled, armoured and ridden as in vanilla: saddle and horse armour are layers of their own over the body, and vanilla's face and leg markings are an overlay layer, not coats. This mob is the base the donkey and the mule start from, so its proportions and gaits are made with care.

Animations wanted, in order of importance: walk, trot, run, idle, graze, rear, sleep, tail_swish, ear_flick, jump (gathering, leap and landing under a rider).

## References

- <https://en.wikipedia.org/wiki/Horse>
- <https://en.wikipedia.org/wiki/Horse_gait>
- <https://minecraft.wiki/w/Horse>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
