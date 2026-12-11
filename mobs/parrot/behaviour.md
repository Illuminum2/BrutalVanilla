# Parrot: behaviour

## Summary

- A small upright jungle parrot with a hooked bill and a long tail hanging below the perch, curious about players and quick to fly off when chased.
- Flies with fast, shallow wing beats, takes off with a spring and lands with the tail fanned and the feet swung forward.
- Standing, it breathes and blinks; it holds a seed in one foot to eat, preens, sleeps with its head tucked back, dances to music and rides on a tamed player's shoulder.
- Reads from far by the hooked bill, the bare pale face, the long pointed tail and the bright wing colours.
- Walk: a slow, rolling waddle on alternating feet, the body tipping from side to side; it never runs, it flies.

## Behaviour

What the idea leaves open, or what the real macaw does differently:

- On the ground a macaw waddles on short legs with its toes turned in; it
  walks only short distances and flies when hurried, so there is no `run`.
- Climbing and sidling along branches with the bill as a third hand is
  the real animal's main way to move in a tree. It is planned (`climb`),
  not made now: the game has no branch to climb along yet.
- Eating: it stands on one foot and lifts the food to the bill with the
  other (most macaws are left-footed), turning it and biting.
- Sleeping: perched, feathers puffed, the head turned back and tucked into
  the back feathers, often on one leg. Waking, it stretches one wing and
  the leg on the same side, then shakes.
- The idea's "bobs its head" and "idle" are the ambient `breathe` plus a
  blink (a texture swap, `parrot_blink`); no `sway`, since a bird holds
  its head still (the bird row of the ambients) and the game turns it to
  look. The head bobbing to a beat is `dance`.
- `dance` and `perch` are new names in the vocabulary, both actions with
  a loop section the game holds.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` rolls and bobs; `head` steadies; `tail` swings late |
| `breathe` | always, on top | `body` swells; `head`, `wing_right`, `wing_left`, `tail` keep their size |
| `fly` | in the air | `wing_right`, `wing_left` beat fast and shallow; `body` level, legs tucked; `tail` steers |
| `take_off` | leaving the ground | `body` crouches; legs push off; wings up, fast first beats |
| `land` | onto the ground or a perch | `body` rears up, `tail` fans down, wings brake, legs swing forward, wings fold |
| `eat_held` | eating | `leg_left` lifts to the bill; `body` leans onto `leg_right`; `head` bites and turns (the loop section) |
| `preen` | standing, at random | `head` to the chest, under `wing_left`, along `tail` (the loop section); rousing shake |
| `sleep` | at night, perched | `body` settles and puffs; `head` turns back onto the back; `leg_left` drawn up; waking: `wing_left` and `leg_left` stretch, shake |
| `dance` | a jukebox plays near it | `head` bobs to the beat, `body` sways side to side, feet step in place (the loop section) |
| `perch` | on a tamed player's shoulder | `body` upright, feet together, `tail` straight down; held with breathing (the loop section) |

## Gait

- Walking: a slow alternating waddle, about 0.3 blocks a second (estimated;
  real ground speeds are not documented). Hurrying: it flies, so no run.
  Flight speed is cited up to about 56 km/h; the wing beat is fast and
  shallow, about 4 beats a second (estimated from parrots of its size).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.70 |
| `leg_right` | 0.50 | 0.70 |

With the step: the body tips over the planted foot (a clear waddle) and
dips a little at each footfall; the head stays steadier than the body
(unsure how much: parrots do not nod like pigeons); the tail swings late,
the other way to the roll.

## Forms and coats

- Sexes: alike in plumage and size. No form.
- Old animals: no visible difference. No form.
- Seasons: no seasonal plumage. No coat.
- Morphs and places: the scarlet macaw has none. The owner's coats follow
  vanilla's parrot colours, each after another parrot species; this
  rework keeps them as coats, not mobs of their own, so a player keeps
  vanilla's five colours. Made: indigo (the idea's blue; `blue` means grey in the vocabulary), green, cyan and grey.
- Juvenile: a young macaw at full size has a shorter tail and a dark eye,
  hard to see at a few blocks. No coat.
- Young: chicks stay in the nest hole until they fledge at adult size, and
  vanilla parrots do not breed. No form.
