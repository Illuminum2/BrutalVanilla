# Wild boar: behaviour

## Summary

- A stocky, front-heavy wild boar that forages busily, roots with its snout and charges when crowded.
- First version: walk, idle, rooting (`graze`) and charge, from the idea; the update adds the run, the attack, sleep and the wallow.
- Reads from far by the big wedge head carried low, the high bristle ridge over the shoulders and the small rump on thin legs.
- Tail flicks, ears twitch and the bristle ridge rises in the charge; the rest follows the body.
- Walk: a quick lateral four-beat walk, short steps, about 20 degrees of leg swing; the charge is a fast trot.

## Behaviour

What the idea leaves open:

- The real animal flicks its thin tail almost all the time and turns its
  ears independently; both are part of the idle and the walk.
- Rooting: the snout goes into the ground and shoves forward and up in
  short pushes, the front legs braced; it chews between bouts (head nods).
- Charge: the head drops so the tusks point forward, the bristle ridge
  stands up, the tail goes straight up (a real alarm sign). The game
  moves it; the animation is a fast trot under that pose.
- Tusks are fixed to the snout; no jaw part.
- Blinking is a texture swap (`wild_boar_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `idle` | standing | `body` breathing; `head` sniff and turn; ear twitches; `tail` flicks |
| `graze` | foraging | `head` down, snout pushes; front legs braced; `body` rocks with each push; `tail` flicks |
| `charge` | crowded by a player | trot on the legs; `head` low; `ridge` up; `tail` up; ears back |
| `run` | fleeing, chasing | gallop on the legs; `body` pitches; `tail` straight up; ears back; `head` level, `ridge` down (both differ from the charge) |
| `attack` | hitting | `head` dips, then tosses up and to its left; `body` heaves after it; all feet planted |
| `fall_asleep` | night | front legs fold (kneeling), then the hind legs; `body` rolls onto its right side; `head` last |
| `sleep` | asleep | `body` breathes; `ear_left` flicks; upper legs twitch |
| `wake_up` | waking | `head` up; onto the belly; front legs up first, then the rump; a shake from `head` to `tail` |
| `wallow` | at mud | down as for sleep; `body` rolls towards its back and rocks; legs kick; up and a short shake |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side), short quick steps. The charge is a fast trot on
  diagonals; the run is a gallop, the gait of a real boar at full speed.
- Speeds: a real boar walks about 1 m/s and trots about 2 to 3 m/s
  (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.60 |
| `front_leg_left` | 0.25 | 0.60 |
| `hind_leg_right` | 0.50 | 0.60 |
| `front_leg_right` | 0.75 | 0.60 |

The gallop (`run`; each foot down 30 % of the cycle, all four in the air
after the second front foot):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.30 |
| `hind_leg_right` | 0.12 | 0.30 |
| `front_leg_left` | 0.45 | 0.30 |
| `front_leg_right` | 0.57 | 0.30 |

Lying down and getting up follow the pig family: down on the knees first,
the rump after; up on the front legs first (sitting), the rump after.

With the step: the body dips on each front foot, the heavy head nods
after it, the tail swings a little and the ears bounce late.
