# Wild boar: behaviour

## Summary

- A stocky, front-heavy wild boar that forages busily, roots with its snout and charges when crowded.
- First version: walk, idle, rooting and charge; all four from the idea.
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
| `rooting` | foraging | `head` down, snout pushes; front legs braced; `body` rocks with each push; `tail` flicks |
| `charge` | crowded by a player | trot on the legs; `head` low; `ridge` up; `tail` up; ears back |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side), short quick steps. Running: a trot on diagonals, used
  for the charge; real boars gallop at full speed, left out.
- Speeds: a real boar walks about 1 m/s and trots about 2 to 3 m/s
  (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.60 |
| `front_leg_left` | 0.25 | 0.60 |
| `hind_leg_right` | 0.50 | 0.60 |
| `front_leg_right` | 0.75 | 0.60 |

With the step: the body dips on each front foot, the heavy head nods
after it, the tail swings a little and the ears bounce late.
