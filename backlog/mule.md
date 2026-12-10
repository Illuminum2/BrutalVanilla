# Mule

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/166

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "mule"
name = "Mule"
rig = "quadruped"
tier = "common"
real_animal = "Mule (Equus asinus × Equus caballus)"
habitat = "Farms and pastures; bred from a horse and a donkey, not found wild"
size = { length = 2.1, height = 1.55, width = 0.65 }   # blocks, standing
neighbours = ["mule", "horse", "donkey"]

[forms]
young = "foal with long legs and a short body"

[coats]
dark = "near-black coat with a pale muzzle; any farm"
```

## What it does

A rework of vanilla's mule (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla mule in the pack and gets our forms, coats and layered animations. The main coat is the dark reddish brown with the pale muzzle. Between its parents: the horse's size and body with the donkey's long ears, heavy head, thin tail and short upright mane. Walks sure-footed with the head level, grazes, flicks its long ears, kicks backwards when crowded. Calm near a player once tamed. It must still be saddled and ridden and carry a chest as in vanilla: saddle and chest are layers of their own. Starts from the horse's build script.

Animations wanted, in order of importance: walk, idle, run, graze, sleep, ear_flick, tail_swish.

## References

- <https://en.wikipedia.org/wiki/Mule>
- <https://minecraft.wiki/w/Mule>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
