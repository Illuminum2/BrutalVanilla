# Dire wolf

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/181

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "dire_wolf"
name = "Dire wolf"
rig = "quadruped"
tier = "signature"
real_animal = "Dire wolf (Aenocyon dirus), extinct"
habitat = "Open plains, cold steppe and dry open woodland, in packs"
size = { length = 1.6, height = 1, width = 0.5 }   # blocks, standing
neighbours = ["wolf", "polar_bear"]

[forms]
old = "grey muzzle, a heavier head and neck, scarred, a torn ear"
young = "pup with a short broad muzzle, round ears and big paws"

[coats]
dark = "near-black coat; woodland"
snow = "pale and thicker; snowy steppe"
winter = "thicker and greyer; the cold season"
```

## What it does

Starts from the grey wolf's build script and animations: the grey wolf is its base, and it must read as that wolf's bigger, heavier relative when the two stand side by side. About a quarter larger, with a broader and heavier head, a wider muzzle and stronger jaws, a deeper chest, a thicker neck with a ruff, and sturdier, slightly shorter legs for its size. The coat is a coarse grey-brown with a darker back; nobody knows the real animal's colour, so it follows the grey wolf's ramps, darker and rougher. Lives and hunts in packs that go for large prey (bison, musk ox, the young of the woolly rhinoceros): trots with the head low, lopes rather than sprints, circles and takes turns rushing in, grips and pulls back with braced legs. Stands its ground where the grey wolf would back off: stares, lowers the head, bares its teeth and growls before it attacks. Hostile to a player who comes near the pack or its kill.

Animations wanted, in order of importance: walk, trot, run, idle, attack, warn, howl (head thrown back), eat_ground, sleep, shake (shaking the coat dry), sniff.

## References

- <https://en.wikipedia.org/wiki/Dire_wolf>
- <https://en.wikipedia.org/wiki/Wolf>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
