# Western capercaillie

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/5

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "western_capercaillie"
name = "Western capercaillie"
rig = "bird"
tier = "common"
real_animal = "Western capercaillie (Tetrao urogallus)"
habitat = "Old conifer forests, on the ground"
size = { length = 0.8, height = 0.7, width = 0.45 }   # blocks, standing
neighbours = ["chicken", "parrot"]

[variants]
cock = "Dark, fan tail of flat planes, red brow"
hen = "Smaller, brown and barred, no fan"
```

## What it does

A turkey-sized forest grouse. The cock is dark with a green-glossed breast, a red brow and a tail it fans upright in display, beak pointing at the sky; the hen is brown and barred. Walks and pecks on the forest floor, bursts into a short loud flight when startled.

Animations wanted, in order of importance: walk, idle (pecking), display (cocks: tail fanned, neck stretched up), fly (short, heavy).

## References

- <https://en.wikipedia.org/wiki/Western_capercaillie>
- <https://commons.wikimedia.org/wiki/Category:Tetrao_urogallus> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
