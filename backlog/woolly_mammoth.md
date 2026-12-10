# Woolly mammoth

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/183

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "woolly_mammoth"
name = "Woolly mammoth"
rig = "quadruped"
tier = "signature"
real_animal = "Woolly mammoth (Mammuthus primigenius), extinct"
habitat = "Cold steppes, tundra and the edges of the ice, in herds"
size = { length = 5.5, height = 3.4, width = 2 }   # blocks, standing
neighbours = ["polar_bear", "camel", "cow"]

[forms]
male = "the bull, a quarter larger, with a higher shoulder hump and much longer tusks that curve round and cross"
old = "tusks worn and one broken short, grey in the face, a patchy coat"
young = "calf with a short trunk, a large head, no tusks and a redder, fluffier coat"

[coats]
dark = "near-black coat; any place it lives"
pale = "light sandy-brown coat; open steppe"
moult = "the winter wool hanging in pale ragged patches; spring and early summer"
```

## What it does

Starts from the African bush elephant's build script and animations, so the two read as relatives: the same trunk, pillar legs and slow rocking walk. What makes it a mammoth: a high domed head, a shoulder hump with the back sloping down to the hips, small ears, a short tail, long tusks that curve outwards and back in, and a long shaggy dark brown coat with a skirt of hair under the belly. The main model is the cow, who leads the herd. Walks with the head nodding, sweeps snow aside with its tusks and pulls up grass with the trunk, raises the trunk to smell the air, dusts itself with snow. The herd closes around the calves when a predator or a player comes near; a threatened one spreads its ears, lifts its head and tusks, trumpets, and charges if that is ignored. It stands next to the woolly rhinoceros on the same steppe and shares its coat ramps.

Animations wanted, in order of importance: walk, idle, run, graze (tusks sweeping snow, the trunk pulling up grass), sniff (trunk raised to the air), warn, charge, attack, trumpet (head and trunk thrown up), sleep.

## References

- <https://en.wikipedia.org/wiki/Woolly_mammoth>
- <https://en.wikipedia.org/wiki/Elephant#Movement>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
