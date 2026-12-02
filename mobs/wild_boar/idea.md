# Wild boar

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/16

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "wild_boar"
name = "Wild boar"
rig = "quadruped"
tier = "common"
real_animal = "Wild boar (Sus scrofa)"
habitat = "Dense woods and reed beds"
size = { length = 1.5, height = 0.95, width = 0.6 }   # blocks, standing
neighbours = ["pig", "hoglin"]

[variants]
winter = "Longer, darker coat with a thicker back ridge"
piglet_stripes = "Young: pale brown with cream stripes along the body"
```

## What it does

Stocky and front-heavy: big wedge head, high shoulders, small hindquarters, a bristly ridge of flat planes along the back. Trots busily, roots in the ground with its snout, and is peaceful until crowded; then it lowers its head and charges in a straight line. Must read as wilder and darker than vanilla's pig, smaller than a hoglin.

Animations wanted, in order of importance: walk, idle, root (snout in the ground, pushing), charge (head low; the game moves it).

## References

- <https://en.wikipedia.org/wiki/Wild_boar>
- <https://commons.wikimedia.org/wiki/Category:Sus_scrofa> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
