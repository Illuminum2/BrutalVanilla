# Red deer

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/14

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "red_deer"
name = "Red deer"
rig = "quadruped"
tier = "common"
real_animal = "Red deer (Cervus elaphus)"
habitat = "Open woods, clearings and hill pastures"
size = { length = 2.0, height = 1.4, width = 0.7 }   # blocks, standing
neighbours = ["horse", "cow"]

[variants]
stag = "Antlers of flat planes, a darker neck mane"
hind = "No antlers, slimmer neck, slightly smaller"
highland = "Greyer and shaggier with a longer neck mane; cold open hills"
```

## What it does

A wary grazer in small herds. Walks with a light, springy step, head high; stops, lifts its head and turns its ears before it relaxes again. Bolts in long bounds when a player comes close. Stags carry antlers made of flat angled planes and roar in autumn with the head stretched forward; hinds have none.

Animations wanted, in order of importance: walk, idle, graze (head down, a few pulls), alert (head up, ears turning), roar (stags, autumn).

## References

- <https://en.wikipedia.org/wiki/Red_deer>
- <https://commons.wikimedia.org/wiki/Category:Cervus_elaphus> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
