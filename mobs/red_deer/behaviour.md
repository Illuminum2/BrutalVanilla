# Red deer: behaviour

## Summary

- A wary herd grazer that walks head-high, freezes with its ears turned when a player nears, and gallops off with the herd if they keep coming.
- It reads from far by the long upright neck, big ears, pale rump patch, slim legs and the stag's tall branching antlers.
- First version: walk, idle, graze, alert, roar (stags only) and run, the escape gallop.
- Ears turn and flick, the short tail flicks, the jaw chews and the body breathes; head and ears follow each step late.
- Walk: a four-beat lateral-sequence walk up to about 1.5 blocks per second; fleeing is a gallop with long leaps.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the stag: it carries the antlers and roars.
- The neck is long and carried up; walk, idle and alert keep the muzzle
  above the withers. Unlike a moose it reaches the grass without
  spreading its legs: the neck bends down, the front legs stay straight.
- Alert is the warning before running: stiff, neck up, ears forward, tail
  raised so the rump patch shows, sometimes a front hoof stamps. Then it
  relaxes or runs.
- Run is the flight, asked in note 2: a gallop with long
  leaps, the head low and forward, tail up. The mod's AI decides when
  (a player near and not sneaking, a hit, a herd mate running); a
  sneaking player gets closer before the deer runs.
- Roar is the rutting call: neck stretched forward and up, jaw open,
  neck and head pumping, two or three bellows. The mod will have seasons and
  plays it in autumn; until then at random, mostly at dusk and night.
- Forms: the hind (`female`) and the old stag (`old`), heavier, with wider
  antlers of more tines and a darker, longer mane. Coat: `highland`,
  greyer and shaggier with a longer neck mane, on every model.
- Real deer lie down to chew the cud for hours: `fall_asleep`, `sleep` and
  `wake_up` (legs folded under the body) are planned for later, with the
  trot.
- Antlers are bone and never move on their own; the hind drops them.
  Blinking is a texture swap (`red_deer_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `idle` | standing | `body` breathes; `jaw` chews; `neck` and `head` turn slowly; one ear flicks or turns; `tail` flicks |
| `graze` | standing on grass, at random | `neck` and `head` down to the grass; `jaw` pulls and chews; `ear_left`, `ear_right` turn; one step between bouts |
| `alert` | a player near, while standing | `neck` and `head` up and still; `ear_left`, `ear_right` forward; `tail` up; `front_leg_right` may stamp; holds, then relaxes |
| `roar` | stag, in autumn; for now at random, mostly at dusk and night | `neck` and `head` forward and up; `jaw` open; neck, head and jaw pump with each bellow; ears back |
| `run` | fleeing | four legs in a gallop; `body` stretches and gathers; `neck` and `head` low and forward; `tail` up; ears back |

## Gait

- Walk: a lateral-sequence walk, the hind foot landing about a quarter
  cycle before the front foot of the same side, up to about 1.5 blocks
  per second (real walk about 1 to 1.5 m/s).
- Run: a gallop from about 4 blocks per second, with long leaps and a
  moment off the ground. The real deer trots in between (about 2 to 4
  m/s); the trot is planned. Speeds are general knowledge and estimates,
  not measurements; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the neck and head nod after each front footfall, the body
rolls slightly, the ears bounce late and the tail sways a little.
