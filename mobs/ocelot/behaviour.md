# Ocelot: behaviour

## Summary

- A shy, low-slung jungle cat, out at dusk and night, that walks silently, freezes, stalks and pounces on chickens.
- Vanilla's ocelot silhouette kept: long body, long tail held low, round head with short rounded ears; our own model and texture with chained blotches.
- Standing is `breathe` and `sway` with the gestures `ear_flick`, `tail_swish` and `sniff`; `alert` is the freeze with one forepaw lifted.
- Walk: a lateral four-beat walk, tail low; a bounding gallop to flee or chase.

## Behaviour

What the idea leaves open:

- The back is level to slightly higher at the rump; the head is carried
  at or below the back line, lower when walking than standing.
- The tail is about half the body's length, held down and curving up
  only at the tip; it lies still while stalking and twitches at the tip.
- Ears are short and rounded and turn onto sounds (the game's); the pale
  spot on their backs is texture.
- Freeze (`alert`): stops mid-step with a forepaw held up, head up and
  still, ears forward, then puts the paw down and goes on.
- Pounce and attack as the lynx's: crouch, hind-end wiggle, leap with
  the forepaws reaching, then the bite.
- Climbing: up the nearest tree in bounds from what cannot climb, and up
  one at its ease to rest in the crown by day. It follows prey up the trunk
  too, not out on thin branches, and gives up after 15 seconds. The speeds
  are estimates.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` slight shoulder roll; `head` low and steady; `tail` low, small swing |
| `run` | fleeing, chasing | four legs in a bound; `body` flexes; `head` low; `ear_left`, `ear_right` back; `tail` straight out |
| `stalk` | approaching prey | legs bent under, body and head low; slow placed steps with pauses; `tail` still |
| `climb` | on a tree trunk | `body` low and level, turned to the bark by the game; one leg after the other, splayed round the trunk, reaches ahead and grips; `head` a little up; `tail` straight out behind |
| `scramble` | on a tree trunk, from danger | as `climb`, both forelegs and then both hind legs in bounds; `ear_*` back |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts and tilts a little |
| `ear_flick` | at random (gesture) | one ear flicks back |
| `tail_swish` | at random (gesture) | the tail tip flicks to one side |
| `sniff` | at random (gesture) | `head` lifts and nods twice |
| `alert` | a sound, a player near | `front_leg_right` lifts and holds, `head` up, ears forward, then relaxes |
| `pounce` | attacking a chicken | crouch, wiggle (loop), leap, land on the forepaws; `tail` swings |
| `attack` | the hit | `head` draws back and bites down |
| `eat_ground` | eating a kill | crouched, `head` down tearing and tilting (loop) |
| `sleep` | day, resting | lies down like a cat, chin on the forepaws, tail curled round; breathing (loop); gets up and stretches |

## Gait

- Walk: lateral-sequence walk, as all cats; the hind foot steps into the
  front print. Running: a bounding gallop; the trot is left out. A
  hunting ocelot walks about 0.3 m/s, travels at 0.8-1.4 km/h on
  average and sprints briefly (general knowledge, not measured); the
  game sets the speeds, the clips match their feet to the ground.
  The `run` bound: hind feet down at 0.00 and 0.06, fore feet at 0.45
  and 0.57, each down 25 % of the cycle, swing 36; 1.562 blocks per
  0.214 s (7.3 blocks per second, the plan speed; re-timed in #253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulders roll a little with each front foot, the
head stays nearly still, the tail swings a little behind the hips.

## Forms and coats

- Sexes look alike (males about a fifth larger): no `female` form.
- `young`: kittens have a big head, big paws, short legs and blurred,
  greyer markings; made, as the idea asks.
- No `old` form: nothing shows with age.
- Coats: the coat varies from tawny to grey across the range, but with
  no clear regions; melanistic ocelots are very rare. No coat is made.
