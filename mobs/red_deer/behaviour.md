# Red deer: behaviour

## Summary

- A wary herd grazer that walks head-high, freezes with its ears turned when a player nears, and gallops off with the herd if they keep coming.
- It reads from far by the long upright neck, big ears, pale rump patch, slim legs and the stag's tall branching antlers.
- Animations: walk, trot, run (the escape gallop), graze, alert, roar (stags), clash (stags in the rut) and sleep; standing is the rest pose with `breathe` and `sway`, and `ear_flick` and `tail_swish` on top.
- The game turns the head and the ears; ears flick, the short tail flicks, the body breathes; head and ears follow each step late.
- Walk: a four-beat lateral-sequence walk up to about 1.5 blocks per second; fleeing is a gallop with long leaps.

## Behaviour

What the idea leaves open, or the real animal does differently:

- In the wild hinds with their calves and stags are in herds of their own,
  about one in three of stags (estimate).
- The main model is the stag: it carries the antlers and roars.
- The neck is long and carried up; walk, trot and alert keep the muzzle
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
  antlers of more tines and a darker, longer mane. Coats, on every model:
  `highland`, greyer and shaggier with a longer neck mane; `winter`, the
  seasonal coat, grey-brown and thicker from the autumn moult (September,
  October) to the next summer coat (May, June), the stag's mane darker
  and further up the neck, the rump patch framed in blackish hair. The
  hind has no mane in any coat.
- Real deer lie down for hours: `sleep` goes down front end first onto the
  folded forelegs, then the hind end; asleep the chin rests on the ground;
  it gets up hind end first, then stretches and shakes.
- Clash: stags in the rut lower their heads, lock antlers and push and
  twist; then one breaks off. The hind's clip is the same, head to head.
- Antlers are bone and never move on their own; the hind drops them.
  Blinking is a texture swap (`red_deer_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | hurrying | four legs in diagonal pairs; `body` bobs twice a cycle; `neck` and `head` nod a little; `tail` a little raised |
| `run` | fleeing | four legs in a gallop; `body` stretches and gathers; `neck` and `head` low and forward; `tail` up; ears back |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 1.75 s |
| `sway` | always (ambient) | `head` drifts a little to each side and nods |
| `ear_flick` | at random, every 3 to 10 s | one ear flicks back and out |
| `tail_swish` | at random, every 4 to 12 s | `tail` flicks to the side and up |
| `graze` | standing or walking on grass, at random | `neck` and `head` down to the grass; a pull every second with `jaw` chewing (the loop); up again |
| `alert` | a player near, while standing | `neck` and `head` up; `ear_left`, `ear_right` forward; `tail` up; `front_leg_right` stamps once; still (the loop); relaxes |
| `roar` | stag, in autumn; for now at random, mostly at dusk and night | `neck` and `head` forward and up; `jaw` open; neck, head and jaw pump with each bellow (the loop); ears back |
| `clash` | two stags in the rut | `neck` and `head` down, antlers forward; `body` leans in on planted legs; pushes and twists (the loop); breaks off with a toss of the head |
| `sleep` | night, or resting | down onto the folded forelegs, then the hind end; `neck` and `head` down, chin on the ground; slow breathing (the loop); head up, hind end up first, the forelegs, a stretch and a shake |

## Gait

- Walk: a lateral-sequence walk, the hind foot landing about a quarter
  cycle before the front foot of the same side, up to about 1.5 blocks
  per second (real walk about 1 to 1.5 m/s).
- Trot: diagonal pairs, between walk and gallop (a real deer about 2 to
  4 m/s).
- Run: a gallop from about 4 blocks per second, with long leaps and a
  moment off the ground, the left hind foot landing first as in the walk
  and the trot: hind feet down at 0.00 and 0.10, front feet at 0.35 and
  0.45, each down 28 % of the cycle, swing 26; 3.57 blocks per 0.435 s
  (8.2 blocks per second, the plan speed; re-timed in #253).
  Speeds are general knowledge and estimates, not measurements; the
  game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the neck and head nod after each front footfall, the body
rolls slightly, the ears bounce late and the tail sways a little.
