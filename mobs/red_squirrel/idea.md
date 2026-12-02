# Red squirrel

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/41

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "red_squirrel"
name = "Red squirrel"
rig = "quadruped"
tier = "ambient"
real_animal = "Red squirrel (Sciurus vulgaris)"
habitat = "Conifer and mixed woods, especially pine and spruce forests"
size = { length = 0.5, height = 0.35, width = 0.25 }   # blocks, standing
neighbours = ["rabbit", "fox"]
```

## What it does

A small, quick tree squirrel with a big bushy tail held curled up over its back and tufted ears. Moves in short bounding hops, stopping to sit up and look around. Left alone it forages on the ground, sits upright nibbling a cone held in its front paws, and buries food. When a player comes near it freezes, flicks its tail, then dashes off and climbs the nearest tree.

Animations wanted, in order of importance: walk (hopping bound), idle (sitting up, tail flicks), eat (sitting, cone in front paws), run.

## References

- <https://en.wikipedia.org/wiki/Red_squirrel>
- <https://commons.wikimedia.org/wiki/Category:Sciurus_vulgaris>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
