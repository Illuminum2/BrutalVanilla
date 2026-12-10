# Platypus

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/175

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "platypus"
name = "Platypus"
rig = "quadruped"
tier = "common"
real_animal = "Platypus (Ornithorhynchus anatinus)"
habitat = "Quiet rivers, creeks and pools with earth banks, in forest and wet woodland"
size = { length = 0.6, height = 0.2, width = 0.3 }   # blocks, standing
neighbours = ["axolotl", "frog", "turtle"]

[forms]
young = "puggle with a short soft bill, a round body and a short tail"

[coats]
shiny = "fur glowing blue-green, as a real platypus looks under ultraviolet light, the bill and feet staying dark; rare, about 1 in 100 anywhere it lives"
```

## What it does

A flat low body with dense dark brown fur and a paler belly, a broad rubbery bill, a flat paddle tail and webbed feet set out to the sides. Swims with the front feet alone, paddling in turn, the hind feet and tail steering, eyes shut; dives to sweep its bill from side to side over the bottom, comes up to float flat and chew. On land it waddles low with the legs sprawled, the webbing folded back, and digs a burrow in the bank to sleep in. Shy: slips under water with a splash when a player comes near. The shiny coat is a rare variation, about one animal in a hundred: the same model with fur that glows blue-green, drawn from the real animal's fluorescence under ultraviolet light.

Animations wanted, in order of importance: swim, walk, idle, forage (bill swept side to side over the bottom), float (resting flat at the surface, chewing), dig, sleep.

## References

- <https://en.wikipedia.org/wiki/Platypus>
- <https://doi.org/10.1515/mammalia-2020-0027>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
