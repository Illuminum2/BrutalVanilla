# Sabre-toothed tiger

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/184

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "sabre_toothed_tiger"
name = "Sabre-toothed tiger"
rig = "quadruped"
tier = "signature"
real_animal = "Smilodon (Smilodon fatalis), extinct; a sabre-toothed cat, not a true tiger"
habitat = "Open woodland, scrub and the edges of cold steppe and plains, where large prey gathers"
size = { length = 2, height = 1.1, width = 0.7 }   # blocks, standing
neighbours = ["polar_bear", "wolf", "ocelot"]

[forms]
old = "one sabre broken short, a grey muzzle, scars on the shoulders"
young = "cub with a round head, big paws, short milk sabres and a spotted coat"

[coats]
spotted = "faint dark spots and blotches on the flanks; woodland and scrub"
snow = "paler and thicker coat; snowy steppe"
winter = "thicker and greyer; the cold season"
```

## What it does

Starts from the tiger's build script and animations, so it moves as one of our big cats, but it is built like a bear in front: very heavy shoulders and forelegs, a thick neck, a deep chest, a back that slopes down to lower, lighter hindquarters, and a short bobbed tail. Two long flat sabre teeth hang below the chin with the mouth shut. The coat is a plain tawny brown with a pale belly; nobody knows the real animal's colour, so the main coat is plain and the spotted one is a coat. An ambush hunter of large prey (bison, the young of the mammoth and the woolly rhinoceros), not a runner: walks heavily with the head low, stalks through cover, bursts out over a short distance, wrestles the prey down with the forelegs and only then bites, the jaw opening very wide. Yawns and snarls to show the sabres as a warning. Hostile to a player who comes close, and gives up a chase quickly.

Animations wanted, in order of importance: walk, idle, run, stalk, pounce, attack (grappling with the forelegs, then the wide-jawed bite), warn (snarl with the jaw wide open), roar, eat_ground, sleep.

## References

- <https://en.wikipedia.org/wiki/Smilodon>
- <https://en.wikipedia.org/wiki/Saber-toothed_predator>
- Footage of the animal moving, side view: search for it and note the leg or wing order.
