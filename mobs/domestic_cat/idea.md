# Domestic cat

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/132

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "domestic_cat"
name = "Domestic cat"
rig = "quadruped"
tier = "common"
real_animal = "Domestic cat (Felis catus)"
habitat = "Villages, farms and houses, and as strays at the edge of settlements"
size = { length = 0.7, height = 0.4, width = 0.25 }   # blocks, standing
neighbours = ["cat", "ocelot"]

[forms]
young = "kitten with a large head and ears, short legs and a thin tail"

[coats]
black = "all black; any village"
red = "ginger tabby; any village"
white = "all white; any village"
calico = "white with black and ginger patches; any village"
tuxedo = "black with a white chest and paws; any village"
siamese = "cream with a dark face, ears, legs and tail; warm villages"
grey = "plain blue-grey; cold villages"
```

## What it does

A rework of vanilla's cat (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla cat in the pack and gets our forms, coats and layered animations. The main coat is the brown tabby. It walks with the tail up, sits upright with the tail around its feet, stalks low with the tail twitching, grooms a paw and sleeps curled up. Shy of a player until tamed, then follows and sits on command. This mob is the base the small wild cats (sand cat and the others) start from, so its proportions and animations are made with care.

Animations wanted, in order of importance: walk, idle, run, sit, sleep, stalk, groom.

## References

- <https://en.wikipedia.org/wiki/Cat>
- <https://minecraft.wiki/w/Cat>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
