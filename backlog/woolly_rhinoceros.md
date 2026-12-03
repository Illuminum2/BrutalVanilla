# Woolly rhinoceros

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/58

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "woolly_rhinoceros"
name = "Woolly rhinoceros"
rig = "quadruped"
tier = "signature"
real_animal = "Woolly rhinoceros (Coelodonta antiquitatis), extinct"
habitat = "Cold steppes and tundra edges"
size = { length = 3.4, height = 1.8, width = 1.2 }   # blocks, standing
neighbours = ["ravager", "cow", "polar_bear"]
ecotype_of = "rhinoceros"

[forms]
old = "a longer, more worn front horn"
```

## What it does

A rhinoceros of the cold, strictly another species, linked to the rhinoceros as its cold-climate form: thick shaggy brown fur over a high shoulder hump and the back, small ears, a short tail, and a long flattened front horn that it swept snow aside with to reach grass and sedges. Grazes alone on cold steppes, sweeping snow with its head; sees poorly and charges like its warm cousin when startled.

Animations wanted, in order of importance: walk, idle, run, graze (sweeping snow with the horn), alert, charge, attack, fall_asleep, sleep, wake_up.

## References

- <https://en.wikipedia.org/wiki/Woolly_rhinoceros>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
