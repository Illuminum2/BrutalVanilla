# land

An action: from `fly`'s first pose onto the ground or a perch, ending at
rest ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## Shape

- Golden eagle: rears up, two braking strokes, feet forward, touches at
  1.0 s, folds the wings, 2.2 s.
- Pipistrelle: wings brake forward, the body rears 30 degrees, touches
  down, the wings fold to the flanks, 1.1 s. A bat landing on a ceiling is
  `roost`, not `land`: land must end at rest.

## What went wrong before

- Pipistrelle: a braking wing raised 100 degrees from its fold cut 1.5
  texels into the torso (`joints`); 60 degrees keeps it under 1.
