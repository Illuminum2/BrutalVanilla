# Crocodile

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/6

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "crocodile"
name = "Crocodile"
rig = "quadruped"
tier = "signature"
real_animal = "Nile crocodile (Crocodylus niloticus)"
habitat = "Warm, slow rivers, swamps and lake shores"
size = { length = 3.0, height = 0.6, width = 0.9 }   # blocks, standing
neighbours = ["turtle", "sniffer"]

[planned]
death_roll = "Spinning along its length in the water with prey held"
```

## What it does

Long, low and armoured: a flat wedge of a head with the teeth showing along a closed jaw, rows of raised scutes down the back and a deep, flattened tail as long as the body. Lies still for long stretches, basking on a bank with the mouth gaping or floating with only eyes and nostrils above the water. On land it either belly-slides or lifts itself into a stiff high walk; in water it tucks its legs against the body and swims with the tail. Ambushes from the water's edge with a sudden lunge and a snap, and hisses with the mouth wide when a player comes close.

Animations wanted, in order of importance: walk (the high walk, body clear of the ground), idle (basking, mouth slowly opening and closing), swim (legs tucked, tail sweeping), lunge (burst forward and snap), hiss (head raised, mouth wide).

## References

- <https://en.wikipedia.org/wiki/Nile_crocodile>
- <https://commons.wikimedia.org/wiki/Category:Crocodylus_niloticus> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
