# Wild boar: behaviour

## Summary

- A stocky, front-heavy wild boar that forages busily, roots with its snout and charges when crowded.
- First version: walk, idle, rooting (`graze`) and charge, from the idea; the first update adds the run, the attack, sleep and the wallow, and moves standing to the ambients `breathe` and `sway` with the gestures `ear_flick`, `tail_swish` and `sniff`.
- Reads from far by the big wedge head carried low, the high bristle ridge over the shoulders and the small rump on thin legs.
- Tail flicks, ears twitch and the bristle ridge rises in the charge; the rest follows the body.
- Walk: a quick lateral four-beat walk, short steps, about 20 degrees of leg swing; the charge is a fast trot.

## Behaviour

What the idea leaves open:

- In the wild a sounder is sows with their young; boars live alone, half of
  them old (shares are estimates).
- The real animal flicks its thin tail almost all the time and turns its
  ears independently: the walk swings them, standing has the gestures
  `ear_flick` and `tail_swish`, and the game turns the ears onto a sound.
- It sniffs the air with the snout raised, often while standing: the
  gesture `sniff`.
- Rooting: the snout goes into the ground and shoves forward and up in
  short pushes, the front legs braced; it chews between bouts (head nods).
- Charge: the head drops so the tusks point forward, the bristle ridge
  stands up, the tail goes straight up (a real alarm sign). The game
  moves it; the animation is a fast trot under that pose.
- Tusks are fixed to the snout; no jaw part.
- Blinking is a texture swap (`wild_boar_blink`).
- The sow (the form `female`) plays the boar's clips on her own smaller
  body: the same gaits, rooting, sleep and wallow. She has no tusks
  showing, so her `attack` is the same toss of the head without them, and
  her low ridge rises in the charge as his does.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `run` | fleeing, chasing | gallop on the legs; `body` pitches; `tail` straight up; ears back; `head` level, `ridge` down (both differ from the charge) |
| `charge` | hit, also as it flees; a sow whose piglets have a threat within 8 blocks | trot on the legs; `head` low; `ridge` up; `tail` up; ears back |
| `breathe` | always (ambient) | `body` widens and settles, one breath in 2 s |
| `sway` | always (ambient) | `head` drifts a little to each side and nods |
| `ear_flick` | now and then (gesture) | one ear back and out, `ear_flick_right` and `ear_flick_left` |
| `tail_swish` | now and then (gesture) | `tail` flicks to one side and the other |
| `sniff` | now and then (gesture) | `head`: the snout lifts, quick small nods |
| `graze` | foraging | `head` down, snout pushes (the loop section: four shoves); front legs braced; `body` rocks with each push |
| `attack` | hitting | `head` dips, then tosses up and to its left; ears and tail; legs and body are the gait's |
| `sleep` | night | front legs fold (kneeling), then the hind legs; `body` rolls onto its right side, `head` last; asleep (the loop section): `body` breathes, `ear_left` flicks, upper legs twitch; `head` up and a look round, onto the belly, front legs up first, then the rump; a shake from `head` to `tail` |
| `wallow` | at mud | down as for sleep; `body` rolls towards its back and rocks, legs kick (the loop section); up and a short shake |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side), short quick steps. The charge is a fast trot on
  diagonals; the run is a gallop, the gait of a real boar at full speed.
- Speeds: a real boar walks about 1 m/s and trots about 2 to 3 m/s
  (general knowledge, not measured). The game sets its own speeds.
- `charge` is played by time: its feet match the ground at 1.57 blocks
  per second (stride 0.787 blocks in its 0.5 s cycle).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.60 |
| `front_leg_left` | 0.25 | 0.60 |
| `hind_leg_right` | 0.50 | 0.60 |
| `front_leg_right` | 0.75 | 0.60 |

The gallop (`run`; each foot down 25 % of the cycle, all four in the air
after the second front foot; a stride of 1.74 blocks in 0.24 s, about 4
strides a second at the plan's 7.3 blocks/s, #253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.25 |
| `hind_leg_right` | 0.12 | 0.25 |
| `front_leg_left` | 0.45 | 0.25 |
| `front_leg_right` | 0.57 | 0.25 |

Lying down and getting up follow the pig family: down on the knees first,
the rump after; up on the front legs first (sitting), the rump after.

With the step: the body dips on each front foot, the heavy head nods
after it, the tail swings a little and the ears bounce late.
