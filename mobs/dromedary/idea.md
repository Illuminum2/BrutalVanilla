# Dromedary

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/167

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "dromedary"
name = "Dromedary"
rig = "quadruped"
tier = "signature"
real_animal = "Dromedary (Camelus dromedarius)"
habitat = "Sand and stone desert, dry scrub and oases"
size = { length = 2.6, height = 2.4, width = 0.9 }   # blocks, standing
neighbours = ["camel", "horse"]

[forms]
young = "calf with long thin legs, a woolly coat and only a small hump"

[coats]
pale = "near-white coat; sand desert"
dark = "dark brown coat; stone desert and scrub"
```

## What it does

A rework of vanilla's camel (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla camel in the pack and gets our forms, coats and layered animations. The main coat is the sandy one, as in vanilla. One hump, a long curved neck, long legs with broad feet. Walks at a pace, both legs of one side moving together, so the body sways; kneels down front legs first and sits with the legs folded under, and gets up hind legs first; chews with the jaw moving sideways, flaps its ears, looks down at a player from above. Calm near a player. It must still be saddled, seat two riders, sit down and dash as in vanilla: the saddle is a layer of its own.

Animations wanted, in order of importance: walk, idle, run, sit (kneeling down and getting up, front legs first down and hind legs first up), browse, sleep, dash (a short leap forward under a rider), ear_flick.

## References

- <https://en.wikipedia.org/wiki/Dromedary>
- <https://minecraft.wiki/w/Camel>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
