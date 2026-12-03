# Mountain bear

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/56

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "mountain_bear"
name = "Mountain bear"
rig = "quadruped"
tier = "common"
real_animal = "Brown bear, inland mountain form (grizzly bear, Ursus arctos horribilis)"
habitat = "High mountain slopes, alpine meadows and open country above the trees"
size = { length = 2, height = 1.4, width = 0.9 }   # blocks, standing
neighbours = ["polar_bear", "goat"]
ecotype_of = "bear"

[forms]
old = "a grey muzzle, scars, a patchier coat"
```

## What it does

The bear of open high country: paler, with grizzled tips on the back and shoulders, a pronounced shoulder hump of digging muscle and long overhanging fur on the neck and belly. Digs for roots and burrowing animals with its long front claws, turning over turf on open slopes; rears more often to look around, having no trees to hide behind, and charges more readily when surprised.

Animations wanted, in order of importance: walk, idle, run, dig, rear, attack, eat_ground, fall_asleep, sleep, wake_up.

## References

- <https://en.wikipedia.org/wiki/Grizzly_bear>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
