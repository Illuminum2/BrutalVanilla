# Domestic pig

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/163

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "domestic_pig"
name = "Domestic pig"
rig = "quadruped"
tier = "common"
real_animal = "Domestic pig (Sus domesticus)"
habitat = "Farmyards, pastures and the edges of woods near farms"
size = { length = 1.3, height = 0.9, width = 0.6 }   # blocks, standing
neighbours = ["pig", "cow"]

[forms]
male = "the boar, heavier in the shoulders, with small tusks"
young = "piglet with a large head, a short body and short legs"

[coats]
dark = "black coat; warm places"
spotted = "pink with dark patches; any farm"
highland = "thick curly woolly coat; cold places"
```

## What it does

A rework of vanilla's pig (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla pig in the pack and gets our forms, coats and layered animations. The main model is the pink pig, as in vanilla. Roots along the ground with its snout, trots in short bursts with the ears flapping, wallows and lies on its side to rest, flicks its curled tail. Calm near a player. It must still be saddled and ridden as in vanilla: the saddle is a layer of its own over the body. Slimmer and shorter in the head than our wild boar, without its bristle crest.

Animations wanted, in order of importance: walk, idle, run, graze, sleep, sniff, tail_swish, ear_flick.

## References

- <https://en.wikipedia.org/wiki/Pig>
- <https://minecraft.wiki/w/Pig>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
