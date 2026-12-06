# Mountain bear: behaviour

## Summary

- A pale, grizzled brown bear of open high slopes that digs up roots and ground squirrels and stands up to look around.
- First version: all ten wanted animations, from walk, idle and run to dig, rear, attack, eat_ground and the three sleep ones.
- Update 1 (issue 79): moved to the layered animations: the ambients `breathe` and `sway` and the gestures
  `ear_flick` and `sniff` instead of `idle`, one `sleep` action, loop sections in `dig`, `eat_ground`, `rear`.
- Reads by the raised, shaggy shoulders, the long front claws and the pale-tipped fur on the back and shoulders.
- Ears, tail, the neck ruff and the belly fringe only follow the body, late and small.
- Walk: a slow lateral four-beat walk up to about 1.5 blocks/s, a gallop when charging or fleeing.

## Behaviour

What the idea leaves open, or the real animal does differently:

- **Rear is looking, not threatening.** A real bear stands up to see and
  scent, not to warn. Here `rear` is only that, with short sniffs at
  the top; the game turns the head to look. Its bluff charge is the
  `run` and a stop, which the game does; a threat display would be
  `warn` (not made). Huffing and jaw popping are sounds, not animation.
- **Dig** works the front legs in turn, claws raking back under the body,
  with now and then a pull at the turf with the teeth (a head jerk). The
  claws are part of the front legs, not parts of their own.
- `eat_ground` follows `dig`: what it dug out is eaten where it lies.
- Sleep is on the belly, head on the front paws (real bears also curl on
  their side; the belly pose reads better with boxes).
- Blinking is a texture swap (`mountain_bear_blink`).
- Forms: `old` from the idea. Females look the same, only smaller: no form.
  Coats: `pale` (blond-tan), as agreed.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and roll; `head` low nod; `ear_left`, `ear_right`, `tail`, `ruff` and the fur follow |
| `run` | charging, fleeing | four legs in a gallop; `body` bunches and stretches; `head` level; `ruff` follows |
| `breathe` | always (ambient) | `body` widens, one breath in 2.5 s; `ruff`, `fringe_*`, `flank_fur_*` rock with it |
| `sway` | always (ambient) | `head` drifts a little to each side and nods |
| `ear_flick` | now and then (gesture) | one ear flicks back and out |
| `sniff` | now and then (gesture) | `head`: the nose lifts, two quick nods |
| `dig` | on grass or dirt, now and then | `front_leg_left`, `front_leg_right` rake in turn; `body` low in front; `head` down, nods and a pull (the loop) |
| `rear` | player in sight, now and then | `body` up about the hips; hind legs planted; front legs hang; short sniffs at the top (the loop) |
| `attack` | player close | `front_leg_right` swipes out and down; `body`, `head` lean in |
| `eat_ground` | after `dig`, food on the ground | `head` down, tearing jerks and chewing nods (the loop) |
| `sleep` | night or rest | lies down on the belly, legs folded, `head` onto the paws; slow breathing and an ear twitch (the loop); `head` up and looks round, `body` pushes up, a long stretch forward, a shake |

## Gait

- Walking: a lateral-sequence walk (hind foot, then the fore foot of the
  same side), about 1 to 1.5 m/s in real bears.
- Running: a gallop, the front feet landing close together; the exact
  foot order (transverse or rotary) is not sure. Real grizzlies reach
  about 13 to 15 m/s. The gait in between (an amble) is left out. The
  game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the body dips onto each front foot, the shoulders roll from
side to side, the head nods after each front footfall,
and the tail, ears and ruff follow late and small.

## Contributor decisions

- No hump box: the shoulders stand only 2 texels above the rump (note 8, option B). Concern: a real grizzly's shoulder hump is clearly visible and the idea asks for a pronounced one; this reads less like a grizzly than the forest bear (4 texels).
- More detail (notes 2, 3, 11, 12): 35 boxes with a stepped back, a dished face, cheek and shoulder fur, paws with three claws each. Concern: the style guide wants mobs that stand next to vanilla without looking more detailed (vanilla polar bear 10 boxes, forest bear 16).
