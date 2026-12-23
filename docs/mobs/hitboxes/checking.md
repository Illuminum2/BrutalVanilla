# Checking hitboxes

How to see the boxes in the lab, and one mob worked through.

## Checking in the lab

`./gradlew :lab:runClient` in `game/` opens the lab
([game/README.md](../../../game/README.md#review)). H shows or hides the boxes
(they are shown at the start).

| Scene | Look for |
|---|---|
| Standing | The cyan box fits the body; the orange boxes sit at the head's and the rump's height, the head box from the chin to the horn tips, with clear space under it |
| Hitting the head | A hit on the head lands; just past it, or under it between chin and ground, misses |
| Hitting the rump | A hit on the rump lands; just past it misses |
| Asleep, Wallowing | The cyan box is down at the lying body; the orange boxes came down with it, none sticking up |
| Grazing, Warning | The front orange box sits on the lowered head; a hit on it lands, one where the head stood misses |
| Walking | The boxes move with the body and turn with it |

## Worked example: the bison

The card: `size = { length = 2.6, height = 1.8, width = 1.0 }`. The
collision box is 1.0 square, from -0.5 to 0.5 along the body, 1.8 high. The
body overhangs it by 0.8 at each end, so it gets parts.

From `measure bison` (texels, the mob faces -z):

| What | Cubes | Texels | Blocks |
|---|---|---|---|
| Head, along | skull, muzzle | z -26 to -15 | 0.94 to 1.63 ahead |
| Head, height | chin (skull, muzzle bottom); horn tips | y 13; y 24 | 0.81; 1.5 |
| Head, width | horns | x -7 to 7 | 0.88 |
| Chest, along | chest | z -16 to 0 | 0 to 1.0 ahead |
| Hump | hump | y 25 to 29 | 1.56 to 1.81 |
| Rump, along | rump; tail | z -1 to 14; 16 | 0.88 behind; 1.0 |
| Rump, height | rump | y 12 to 23 | 0.75 to 1.44 |
| Rump, width | rump | x -7 to 7 | 0.88 |
| Whole model | | z -26 to 16 | centre 0.31 toward the head |

The head part runs from a little into the box (0.45) to the muzzle (1.63,
rounded to 1.65), so `along = 1.05`, `length = 1.2`. From the chin to the
horn tips, `bottom = 0.8`, `top = 1.5`; `width = 0.9`. The rump part runs
from 0.4 behind (a little into the box) to the tail at 1.0, so `along =
-0.7`, `length = 0.6`; `bottom = 0.7`, `top = 1.45`, `width = 0.9`.

| | Head part | Rump part |
|---|---|---|
| Standing | 0.45 to 1.65 ahead, 0.8 to 1.5 high | 0.4 to 1.0 behind, 0.7 to 1.45 high |
| Asleep (box 1.4, down 0.4) | 0.4 to 1.1 high | 0.3 to 1.05 high |
| Wallowing (box 1.2, down 0.6) | 0.2 to 0.9 high | 0.1 to 0.85 high |
| Grazing (`hit`) | 0.05 to 1.0 high | as standing |
| Warning (`hit`) | 0.55 to 1.35 high | as standing |

The graze and the warning hold the head low, so their `[play]` lines give
the head part those places ([head down](special-cases.md#head-down)). The charge's run
keeps the head at 0.7 to 1.5, and the strike has no hold: both keep the
standing part.
