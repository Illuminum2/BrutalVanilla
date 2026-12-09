# White rhinoceros

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/37

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "white_rhinoceros"
name = "White rhinoceros"
rig = "quadruped"
tier = "signature"
real_animal = "White rhinoceros (Ceratotherium simum)"
habitat = "Dry savanna and open grassland with scattered trees and waterholes"
size = { length = 3.2, height = 1.7, width = 1.2 }   # blocks, standing
neighbours = ["ravager", "cow", "camel"]

[variants]
woolly = "thick shaggy brown fur over the shoulders and back, a longer front horn; cold steppes and tundra edges"
```

## What it does

A huge, barrel-bodied grazer: a long head carried low with two horns on the snout (the front one much longer), small eyes, tube-shaped ears that turn on their own, thick folded skin over the shoulders and hips, and short pillar legs. Grazes slowly in small groups with its wide square lips to the ground, wallows in mud at waterholes and stands dozing in the heat. Sees poorly but hears and smells well: when a player comes close it lifts its head, turns its ears and snorts, then trots off or, if cornered or startled, charges in a straight line with its head down and the horn forward.

Animations wanted, in order of importance: walk, idle (grazing, ears turning), alert (head up, ears and nose toward the noise, a snort), charge (head down, a heavy gallop), wallow.

## References

- <https://en.wikipedia.org/wiki/White_rhinoceros>
- <https://commons.wikimedia.org/wiki/Category:Ceratotherium_simum>
- <https://en.wikipedia.org/wiki/Woolly_rhinoceros>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
