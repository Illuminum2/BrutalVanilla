# Lynx: behaviour

## Summary

- A shy, long-legged wild cat that sits still and watches, stalks low and pounces on small animals.
- First version: walk, idle (standing, watching), stalk and pounce; all four from the idea. Moved to the
  layered clips (2026-12): standing is the ambients `breathe` and `sway` with the gestures `ear_flick`
  and `tail_swish`; `run`, `attack`, `eat_ground` and `sleep` added.
- Reads from far by the black ear tufts, the cheek ruff with its beard under the jaw, the stub tail with the black tip and the spotted coat; a compact, blocky cat of wolf size (owner's rework).
- Ears flick and the tail tip flicks (gestures); turning the ears and the head towards a sound is the
  game's; blinking is a texture swap.
- Walk: a slow lateral four-beat walk, hind feet stepping into the front prints, about 25 degrees of leg swing.

## Behaviour

What the idea leaves open:

- The hind legs are longer than the front legs, so the back slopes
  slightly down to the shoulders; the head is carried at or just below
  the back line when walking.
- Sitting is the cat way: haunches on the ground, hind legs folded
  forward under the body, front legs straight, body tilted up. Ears turn
  independently towards sounds, the head turns slowly, the tail lies on
  the ground and twitches only at its tip.
- Stalk: body and head low, shoulders working, slow placed steps with
  a pause between them; the tail stays low and still.
- Pounce: a short crouch with the hind end wiggling, then both hind legs
  push off and the front legs reach forward with the paws spread. The
  game moves it; the animation is the crouch, the leap and the landing.
- The ruffs and tufts are fixed to the head and ears; no jaw part.
- Climbing: a good climber. It saves itself from wolves up a tree
  ([Wikipedia](https://en.wikipedia.org/wiki/Eurasian_lynx)), and now and
  then lies up there by day
  ([animalia.bio](https://animalia.bio/eurasian-lynx?letter=l)). It follows
  prey up the trunk, not out on thin branches, and gives up after 15
  seconds. The speeds are the ocelot's, an estimate.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` shoulder roll; `head` steady; `ear_left`, `ear_right`, `tail` follow |
| `run` | chasing, fleeing | four legs in a bound; `body` heave; `head` low, `ear_left`, `ear_right` back, `tail` up, rocking with the bounds |
| `stalk` | approaching prey | slow walk with the legs angled under the body so it sits lower (one box per leg, no knee); `head` low and forward; `tail` low |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts, nods and tilts a little |
| `ear_flick` | at random (gesture) | one ear flicks back and out |
| `tail_swish` | at random (gesture) | the tail's tip flicks to one side |
| `pounce` | attacking prey | crouch, hind-end wiggle (loop), a hop: hind legs push, front legs reach; land on the forepaws; `tail` swings for balance; ears back |
| `attack` | the hit | `head` draws back and bites forward and down; ears flat |
| `eat_ground` | eating a kill | crouched, `head` down tearing and tilting (loop) |
| `sleep` | night, resting | sits, lies down like a cat with the chin on the forepaws; breathing, an ear twitch, a tail flick (loop); wakes and looks round, gets up front first, stretches |
| `climb` | on a tree trunk | `body` low and level, turned to the bark by the game; one leg after the other, splayed round the trunk, reaches ahead and grips; `head` a little up; `tail` straight out behind |
| `scramble` | on a tree trunk, from danger | as `climb`, both forelegs and then both hind legs in bounds; `ear_*` back |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side), like all cats. Running: a trot at middle speed and a
  bounding gallop when chasing. The trot is left out; `run` is the bound
  (hind feet landing almost together, then the fore feet one after the
  other, each foot down 24 % of the cycle; from memory of cats bounding,
  not checked against references).
- Speeds: a lynx walks about 1 m/s and sprints about 15 m/s over a few
  bounds (general knowledge, not measured). The game sets its own speeds.
  The clips' natural speeds: `walk` 0.478 blocks per 1.0 s, `run` 2.636
  blocks per 0.31 s (8.5 blocks per second, swing 42; the plan speed of
  #253 at a calmer 3.2 bounds a second).
- `stalk` is played by time: its feet match the ground at 0.21 blocks per
  second only (stride 0.334 blocks per 1.6 s).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulders roll a little with each front foot, the
head stays level (a cat's head moves least of all), the tail swings
slightly and the ears stay still.

## Contributor decisions

- Note 2: about twice the idea's size (card 1.2 x 0.75 x 0.4 -> 2.4 x 1.2 x 0.6 blocks); replaced in the owner's rework (note 24) by wolf size, 1.35 x 1.25 x 0.5 blocks with the back at 13 texels like the wolf's, a little larger than a real lynx (shoulder 60-75 cm).
- Note 22: the idle lay down (sphinx) instead of sitting; replaced in the owner's rework (note 27) by a standing idle.
- Note 23: the snow coat's cheek ruff hangs a texel lower; since the rework a plane 6x1 under the beard in the group `coat_snow_ruff`, shown with the snow coat only.
- Note 25 (owner's rework): the back is level on four legs of one length, as the reference; a real lynx's rump stands a little higher on its longer hind legs.
