# Goblin

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/18

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "goblin"
name = "Goblin"
rig = "biped"
tier = "common"
real_animal = "None: a creature of the modpack, no real animal"
habitat = "Goblin villages in forests and hills"
size = { length = 0.5, height = 1.1, width = 0.6 }   # blocks, standing
neighbours = ["zombie", "piglin", "villager"]

[variants]
black = "Black skin, same model; in game it deals more damage and has more health. Lives in the same villages"
```

## What it does

A small, hunched, wiry goblin with long arms, a big head with large pointed ears and a mean face. It lives in packs in the goblin village. Alone it is cowardly and keeps its distance; in a group it charges the player, hitting with a club. It flees at low health. The black variant is the same goblin, only black; the mod gives it more damage and health. The look follows the goblins of Gothic 1 and 2, in blocky Minecraft style: a reference for the feel only, our own model and texture.

Animations wanted, in order of importance: walk, idle (hunched, looking around), attack (club swing), run.

## References

- The goblins of Gothic 1 and 2 (reference for the look; never copied or traced)
