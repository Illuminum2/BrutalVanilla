# Common pipistrelle

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/177

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "common_pipistrelle"
name = "Common pipistrelle"
rig = "bird"
tier = "ambient"
real_animal = "Common pipistrelle (Pipistrellus pipistrellus)"
habitat = "Caves, dark overhangs, hollow trees and roof spaces; out over open ground and water at night"
size = { length = 0.3, height = 0.3, width = 0.3 }   # blocks, standing
neighbours = ["bat", "parrot"]
```

## What it does

A rework of vanilla's bat (style guide, mob reworks): it keeps the vanilla silhouette and character so a player still knows it at once, with a model of our own and a texture drawn from scratch, never a changed vanilla one. It replaces the vanilla bat in the pack and gets our forms, coats and layered animations. A small furry brown body, a short dark muzzle, large rounded ears and dark skin wings about 0.9 blocks across when spread. It uses the bird rig: the wings are the rig's wings, the small hind feet its legs. Flies in quick erratic loops and sudden turns, with deep fast wing beats. Rests hanging upside down from a ceiling by its feet, wrapped in its folded wings, as in vanilla, and drops into flight when a player comes near. The rig's walk is a short clumsy crawl on wrists and feet, wings folded, which it rarely shows.

Animations wanted, in order of importance: fly, sleep (hanging upside down, wrapped in the wings), take_off (letting go of the ceiling and dropping into flight), land (swinging up to grip the ceiling), walk (the crawl), idle, ear_flick.

## References

- <https://en.wikipedia.org/wiki/Common_pipistrelle>
- <https://en.wikipedia.org/wiki/Bat_flight>
- <https://minecraft.wiki/w/Bat>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
