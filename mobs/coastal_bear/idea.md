# Coastal bear

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/57

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "coastal_bear"
name = "Coastal bear"
rig = "quadruped"
tier = "common"
real_animal = "Brown bear, coastal form (Kodiak bear, Ursus arctos middendorffi, and the coastal brown bears)"
habitat = "River mouths, salmon streams and shores"
size = { length = 2.5, height = 1.6, width = 1.1 }   # blocks, standing
neighbours = ["polar_bear", "cow"]
ecotype_of = "bear"

[forms]
old = "a grey muzzle, scars, a patchier coat"
```

## What it does

The largest and sleekest brown bear: short fur with no overhanging tufts and a heavy belly. Stands in the current of a stream to catch fish with a quick bite or a swipe, wades and swims well, and gathers along good streams with other bears, keeping its distance. Rears and charges like the forest bear when cornered.

Animations wanted, in order of importance: walk, idle, run, swim, catching a fish in the current, eat_ground, rear, fall_asleep, sleep, wake_up.

## References

- <https://en.wikipedia.org/wiki/Kodiak_bear>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
