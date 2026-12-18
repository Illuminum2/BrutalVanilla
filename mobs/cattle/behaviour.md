# Cattle: behaviour

## Summary

- The vanilla cow reworked: a calm, heavy grazer in small herds, still read at once as the cow, with a model and texture of our own.
- Standing, it breathes, lets its head drift, flicks an ear and swishes its tail at flies.
- It grazes head down with a tearing jerk, lies down front knees first to sleep, trots off heavily when hurt and gallops when it panics.
- The main model is the cow (with udder); the bull and the calf are forms, black, black-and-white and Highland are coats.
- Walk: a slow lateral four-beat walk with a nod on every front footfall, about 1 m/s; a heavy diagonal trot to hurry, a short gallop when fleeing.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- **Eating is `graze`, not `eat_ground`.** The vocabulary keeps
  `eat_ground` for meat-eaters; a cow wraps its tongue round a tuft and
  tears it off with a short sideways jerk of the head, then chews with
  the head low and takes a slow step on.
- **Lying down as cattle do:** front knees first (it kneels, rump still
  up), then the hind end drops; it lies on its folded legs, never flat
  on its side for long. It gets up hind end first, then the forelegs.
  Its deep sleep is short, with the head turned back against its flank;
  box parts cannot fold the neck that far, so the model turns neck and
  head to the left and rests the head low beside the left shoulder.
  The rest of the lying time it chews the cud with the head up.
- **Chewing the cud** is a slow sideways grind of the lower jaw, about
  one chew a second, with a swallow and a new cud every minute or so.
  With no jaw part it can only show as a small head motion; for now it
  is the chewing nods inside `graze`, and `chew` is planned for later.
- **Fleeing:** real cattle break into a heavy trot and, when they
  panic, a short gallop, and stop after a few metres: `trot` for hurrying
  and trotting off when hurt, `run` (the gallop, head low, tail up) for a
  panic.
- No blinking part: a `cattle_blink` texture swap.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `head` nod; `tail`, `ear_right`, `ear_left` follow |
| `trot` | hurrying, hurt | four legs in diagonal pairs; `body` bob; `head` nods less than in the walk; `tail` follows |
| `run` | panic | four legs in a gallop; `body` heave and pitch; `head` low; `tail` up |
| `breathe` | always | `body` swells and settles |
| `sway` | standing | `head` drifts to each side and nods; ears follow |
| `graze` | standing on grass, at random | `head` down, tearing jerk, chewing nods (the loop), up again |
| `sleep` | night, resting | `body` kneels, then the hind end drops; legs bend at knee and hock (`*_shin_*`), the belly rests on the ground; `neck` and `head` turned to the left, the chin on the ground beside the left shoulder (the loop); up hind end first |
| `ear_flick` | at random | `ear_right` or `ear_left` flicks back |
| `tail_swish` | at random | `tail` swishes to one side and back |

## Gait

- Walking: lateral-sequence walk (each hind foot, then the fore foot of
  the same side), about 1 to 1.3 m/s on pasture. Hurrying: a diagonal
  trot, about 2.5 m/s. Fleeing: a gallop, which cattle keep up only for a
  short way, roughly 8 to 10 m/s at most (general knowledge, not
  measured). Whether cattle gallop transverse or rotary I am not sure;
  the table below is a transverse gallop, as for the bison. The game sets
  its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.68 |
| `front_leg_left` | 0.25 | 0.68 |
| `hind_leg_right` | 0.50 | 0.68 |
| `front_leg_right` | 0.75 | 0.68 |

Trot (`trot`): the diagonal pairs land together, at 0.00 and 0.50,
duty factor 0.45.

Gallop (`run`); the short duty and a 34 degree swing give a 2.9 block
stride, so the clip travels the plan's 6.9 blocks/s at 2.4 strides a
second (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.28 |
| `hind_leg_right` | 0.10 | 0.28 |
| `front_leg_left` | 0.45 | 0.28 |
| `front_leg_right` | 0.55 | 0.28 |

With the step: the head dips after each front footfall (two nods per
stride), the barrel rolls a little towards the leg in swing, the hips
rise and fall over the hind legs, and the tail swings late and small.

## Forms and coats

- **Sexes:** they differ at a few blocks: the bull has a thick crested
  neck, heavier shoulders, thicker horns and no udder. Made: the form
  `male` (the main model is the cow, as in vanilla).
- **Old:** an old cow or bull shows nothing a player would see (horns
  hardly change). Not made.
- **Season:** cattle kept outdoors grow a longer winter coat, but at a
  few blocks it barely shows on most breeds. Not made.
- **Morphs:** cattle come in many colours by breed: black (Angus),
  black-and-white (Holstein), red, cream-white (Charolais), brown with
  white patches (the main model, as vanilla's cow). Made: `dark` and
  `spotted` from the idea; `pale` (cream-white) not made, as the
  contributor chose.
- **Place:** Highland cattle on cold hills are shaggy, red-brown, with
  long wide horns. Made: the coat `highland`, its horns and fringe as
  `coat_highland_*` parts.
- **Full-sized young:** looks like the adult. No `juvenile`.
- **Young:** a calf is met beside every herd: long legs, short body,
  large head, no horns, no udder. Made: the form `young`.
- **Mobs of their own,** not coats: yak (*Bos grunniens*) and water
  buffalo (*Bubalus bubalis*) have species names of their own; possible
  ideas for the backlog.

In the models (texels): the bull's barrel is 14 x 12 x 24 against the cow's 12 x 11 x 22, on legs
of the same length (real bulls stand 10 to 15 % taller; the game may scale), its neck 8 x 9 standing
a texel above the head as the crest, its horns 3 x 2 x 2 with 2 x 2 x 2 tips against 2 x 1 x 1 and
1 x 2 x 1. The calf is 22 long and 17 high against 34 and 21, on legs 9 long (8 of its 15 texels of
height under the barrel, 0.53, against 10 of 21, 0.48), its head 6 of 13 long (0.46 against 0.36).
Each form's lying down is worked out from its own knee (cow and bull 5, calf 4), hock (6, 5) and
belly heights, so all three rest the belly on the ground (#346).
The Highland coat's forelock and long horns are `coat_highland_*` parts in every model (the calf
has the forelock only).

