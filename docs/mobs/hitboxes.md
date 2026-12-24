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
head in front, the rump behind. On a trunk the box stays upright and the
parts lie along the bark with the body
([climbers](../behaviour/working/climbers.md#on-the-bark)).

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
([head down](hitboxes/special-cases.md#head-down)).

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

The least size, and being generous. [Hit parts of small, lying and grazing mobs](hitboxes/special-cases.md#small-and-thin-mobs).

## Lying down

How `height` in `[play]` lowers the boxes. [Hit parts of small, lying and grazing mobs](hitboxes/special-cases.md#lying-down).

## Head down

An action's own place for a part: `hit` in `[play]`. [Hit parts of small, lying and grazing mobs](hitboxes/special-cases.md#head-down).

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

The lab's keys and what to try. [Checking hitboxes](hitboxes/checking.md#checking-in-the-lab).

## Worked example: the bison

From the model's numbers to the card's `[hit]`. [Checking hitboxes](hitboxes/checking.md#worked-example-the-bison).
