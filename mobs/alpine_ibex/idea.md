# Alpine ibex

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/9

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "alpine_ibex"
name = "Alpine ibex"
rig = "quadruped"
tier = "common"
real_animal = "Alpine ibex (Capra ibex)"
habitat = "Steep rock faces and high mountain meadows"
size = { length = 1.4, height = 1.0, width = 0.5 }   # blocks, standing
neighbours = ["goat", "sheep"]

[variants]
male = "Long horns, a short beard"
female = "Short thin horns, lighter coat"
```

## What it does

A compact mountain goat with long, back-curving ridged horns (flat planes for the curve). Stands on ledges for long stretches, chewing; moves over rock in short sure hops. Two males rear up and crash horns. Flees uphill. Must read as heavier-horned and browner than vanilla's goat.

Animations wanted, in order of importance: walk, idle (chewing, ear flick), leap (the hop between ledges), clash (rear up and strike down with the horns).

## References

- <https://en.wikipedia.org/wiki/Alpine_ibex>
- <https://commons.wikimedia.org/wiki/Category:Capra_ibex> (photos; record author and licence)
- Footage of the animal moving, side view: search for it and note the leg or wing order.
