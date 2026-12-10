# Capybara

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/182

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "capybara"
name = "Capybara"
rig = "quadruped"
tier = "common"
real_animal = "Capybara (Hydrochoerus hydrochaeris)"
habitat = "Banks of slow rivers, lakes, swamps and flooded grassland in warm places"
size = { length = 1.1, height = 0.6, width = 0.45 }   # blocks, standing
neighbours = ["pig", "rabbit", "axolotl"]

[forms]
young = "pup with a large head, a short body and paler, fluffier fur"

[coats]
dark = "dark brown coat; shaded swamp and jungle rivers"
pale = "sandy yellow-brown coat; open flooded grassland"
```

## What it does

A barrel-shaped body with coarse reddish-brown fur, a large blunt square head with small round ears and the eyes and nostrils set high, short legs with partly webbed feet and no tail to speak of. Lives in groups at the water's edge: grazes on the bank with the head down, sits upright on its haunches like a dog and stays still for a long time, lies in the shallows, wallows in mud. Swims low with only the eyes, ears and nostrils above the water and dives to get away. Barks an alarm that sends the whole group into the water. Unbothered by a player who walks up slowly, and by other animals: birds and other small mobs may sit on its back.

Animations wanted, in order of importance: walk, idle, swim, graze, sit (upright on the haunches, held), run, sleep, ear_flick, alert.

## References

- <https://en.wikipedia.org/wiki/Capybara>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
