# Hitboxes

Where a mob can be hit, and how to shape it. A mob has at most three boxes:
one collision box and up to two hit parts. The game builds them from the card
(`size`, `[hit]`, and `height` in `[play]`); nothing is typed in Java
([game/README.md](../../game/README.md#body-shape)). All numbers are blocks.

## The boxes

| Box | Drawn in the lab | Counts for |
|---|---|---|
| **Collision box** | Cyan | Everything: walking into blocks, pushing, suffocating, and being hit |
| **Hit part** | Orange | Being hit only: the crosshair (punches, using an item on it), arrows and other projectiles, the spear's reach |

The collision box is square and centred on the mob: its side is the card's
`width`, its height the card's `height`. You do not shape it; the card's
`size` does. The hit parts cover what sticks out of it on a long body: the
head in front, the rump behind.

## How many boxes

**Two to three in all**, the collision box included. Never more, for two
reasons:

- **Cost.** Every pick, arrow and spear thrust tests each box of every mob
  near its path. One or two extra boxes are cheap; a chain of them along the
  body is not.
- **The pick's reach.** The game only looks at a mob whose collision box lies
  near enough to the ray: vanilla looks within a block, the kit within three
  (strictly; an arrow's own size and hit margin bring that to 2.95). A part
  further out is never found. So no part may reach more than **2.9** past the
  collision box, on any side, at any facing: enough for the orca's 2.6, and
  within the 3 blocks the server allows a hit past the player's reach to the
  collision box. `check` works this out as
  `|along| + max(width, length) / 2 - side / 2` and refuses more, for the
  card's parts and the derived ones alike.

## When a mob gets parts

**One box is right** for a mob that is about as long as it is wide (a bear
cub, a chicken, a frog): its body barely sticks out of the box.

**Parts are worth it** when the body sticks out of the box by at least 0.5 at
each end: `(length - width) / 2 >= 0.5` (a bison, a horse, a crocodile).

Without a `[hit]` table such a mob gets a part at each end, as wide and as
high as the collision box, from the end of its length back to the box (a copy
of the box, moved by the overhang, where the overhang is shorter than the
box's side). They reach the ground, so a shot under the head still hits.
Write `[hit]` to fix that.

## The card's `[hit]`

```toml
[hit]   # blocks: the hit parts besides the collision box (docs/mobs/hitboxes.md)
head = { along = 1.05, bottom = 0.8, top = 1.5, width = 0.9, length = 1.2 }   # chin to horn tips, to the muzzle
rump = { along = -0.7, bottom = 0.7, top = 1.45, width = 0.9, length = 0.6 }  # hindquarters to the back
```

One line per part, at most two. The name is free (`head`, `rump`, `tail`).

| Key | Means |
|---|---|
| `along` | Where the part's centre is along the body, from the mob's centre: + ahead, - behind |
| `bottom`, `top` | Heights above the feet, standing |
| `width` | Across the body |
| `length` | Along the body |

An action can move a part while it holds: `hit` in its `[play]` line
([head down](#head-down)).

`check` refuses:

- more than two parts;
- `top` not above `bottom`, or `bottom` below 0;
- a part under 0.5 in width, length or height;
- a held override above the lowered height of an action that gives one;
- a part reaching past the card's length or width by more than 0.35 (the
  model's mass may sit off the centre a little: the bison's is 0.31 toward
  the head, which is why its head part reaches 1.65 against half a length of
  1.3);
- a part entirely inside the collision box, which adds nothing;
- a part reaching more than 2.9 past the collision box (above); without
  `[hit]`, a derived part too.

After a change to `[hit]`, write the play data again: `python
tools/assets.py play <id>`.

**Turning.** The parts stay axis-aligned boxes. The centre follows the body's
facing exactly; the length lies on the axis nearest the facing and the width
on the other. At the four quarter turns the part is exact; turned 45 degrees
its corners are off by at most half the difference between length and width.
Keep the two close and nobody sees it.

## Measuring the parts from the model

Run `python tools/assets.py measure <id>`. It prints every cube from..to in
texels (16 per block): x across (+ is the mob's right), y up from the feet,
z along the body (the mob faces -z, so `along = -z / 16`).

1. **Find the collision box.** Its half side is `width / 2` around z = 0. Only
   what lies outside it needs a part.
2. **The head part.** `bottom` is the chin (the head's lowest cube, not the
   beard or the mane); `top` the top of the head, or the horn tips. Its front
   is the muzzle, or 2.9 past the collision box if the muzzle lies further
   out. Its back is the collision box's front face (`width / 2`); let it
   overlap the box a little rather than leave a gap. `width` is the head's
   width with the horns.
3. **The rump part.** From the collision box's back face to the end of the
   hindquarters (the tail's root is fine); `bottom` the belly under the
   hindquarters, `top` about the back.
4. **Round** to the nearest 0.05 and write `along = (front + back) / 2`,
   `length = front - back`.

## Small and thin mobs

Be slightly generous. The collision box is at least 0.5 wide and 0.5 high
whatever the card says, so a standing eagle (0.5 wide, 0.8 high) or a bat
(0.3) gets a box a little larger than its body and stays hittable. Parts
follow the same least size: 0.5 in each direction. A long thin fish (1.75 by
0.25) gets parts 0.5 wide around a body 0.25 wide. Exact-ish for big mobs,
generous for small ones.

## Lying down

An action with a `height` in `[play]` (sleep, wallow) lowers the collision box
while it holds and raises it when the mob gets up. The parts come down with
the body by as much as the box: asleep at 1.4, the bison's 1.8 box comes down
0.4, and so do its head and rump parts. A part does not go below the ground
and keeps at least 0.5 of height. A raised head can reach above the back
within the same search distance. Give it an explicit lower place for
sleep or it will still stick up after the body drops. The parts are moved
when the hold starts and ends, never per tick.

## Head down

An action with a loop section can give a part its own place while it holds,
with `hit` in its `[play]` line. Give only the keys that change; the others
stay as `[hit]` has them:

```toml
graze = { loop = [1.35, 3.75], claims = ["head"], hit = { head = { bottom = 0.05, top = 1.0 } } }
```

The game moves the part when the hold starts and back when the action
leaves the hold (a release, a hurry or a cut), never per tick, so measure
the part in the hold: where the head's cubes lie through the loop section
(in Blockbench, at a few of its frames), rounded to the nearest 0.05. The
ways in and out keep the standing place. `check` holds the part to the rules of
`[hit]`, with the action's `height` as the box's height if it has one,
and refuses a `hit` on an action without a loop section or naming a part
`[hit]` lacks. A part placed this way lies as written: it does not come
down with a lowered box.

A gait cannot move a part. The bison's run carries its head 0.1 below its
part, which is close enough.

## What not to do

- **No boxes for legs, tails, wings, horns, ears, beards.** They are thin and
  move; a shot that clips one is fine as a miss. Cover the mass only.
- **Do not trace the silhouette.** Two parts are a rough head and a rough
  rump, not a fit of every cube.
- **Do not reach to the ground under a head** that is carried high: that is
  what the derived copies do, and what `[hit]` is for.
- **Do not push a part past the reach** (2.9) to cover a long snout or a tail
  tip; `check` refuses it, and the game would never find it.
- **Do not change the card's `size` to move the collision box.** The size is
  the mob's real size; shape the parts instead.

## Checking in the lab

`./gradlew :lab:runClient` in `game/` opens the lab
([game/README.md](../../game/README.md#review)). H shows or hides the boxes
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
the head part those places ([head down](#head-down)). The charge's run
keeps the head at 0.7 to 1.5, and the strike has no hold: both keep the
standing part.
