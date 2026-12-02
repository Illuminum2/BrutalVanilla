# Red deer: behaviour

## Summary

- A wary herd grazer that walks head-high, grazes in short bouts and freezes with its ears turned when a player comes near.
- First version: walk, idle, graze, alert, roar (the stag's autumn call) and the bolt; the idea's five plus the escape.
- Reads from far by the long neck carried up, the pale rump patch, the slim legs and the stag's tall antlers.
- Tail, ears and the stag's neck mane follow the body late and small; the body breathes in the idle.
- Walk: a four-beat lateral-sequence walk with long light steps at about 1.2 m/s; the bolt is a bounding gallop that leaves the ground between bounds.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The head stays high at all times except when grazing: the neck is carried
  up and level, so walk, idle and alert all keep the muzzle above the
  shoulders. Only `graze` lowers it.
- `alert` is a short pose, not a walk: the deer stiffens, the neck goes up
  and the ears turn forward, sometimes one front hoof stamps, then it
  relaxes. It is the warning before a bolt.
- `bolt` is the escape, not a faster walk: the deer turns away and bounds,
  both hind feet then both front feet, with a moment off the ground between
  bounds. It starts when a player comes within about 10 blocks and is not
  sneaking, and after any hit; a sneaking player may come closer. The 10
  blocks is the game's value; the animation is the same at any speed.
- `graze` is head down in small pulls, a few chews, one or two steps
  between bouts; no jaw part, so the chewing is a head nod.
- `roar` is the stag's only, in autumn: neck and head stretch forward and
  slightly down, the body swells, two or three bellows, then back to idle.
  Hinds do not roar, so a hind variant keeps the animation but only the
  base stag plays it.
- The neck is its own part (`neck`) because the deer bends it rather than
  the whole head; antlers are fixed to the head and have no group of their
  own.
- Blinking is a texture swap (`red_deer_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `idle` | standing | `body` breathing; `neck` and `head` turn and sniff; one ear flick; `tail` sway; blink swap |
| `graze` | standing on grass, at random | `neck` and `head` down to the ground, small pulls and nods; a step between bouts |
| `alert` | a player comes near, while standing | `neck` and `head` up and still; `ear_left` and `ear_right` turn; holds, then relaxes |
| `roar` | stag, autumn, standing | `neck` and `head` stretch forward; `body` swells; two or three bellows; ears back |
| `bolt` | a player within ~10 blocks, not sneaking, or after a hit | all four legs bound together in pairs; `body` stretched and gathered; `neck` low and forward; `tail` up; `ear_left` and `ear_right` back |

## Gait

- Walking: a lateral-sequence walk, left hind, left fore, right hind,
  right fore, the hind foot landing a moment before the fore foot of the
  same side. Hurrying keeps the same walk; a trot on diagonals comes at
  about 2 to 3 m/s, and the bolt is a bounding gallop: the hind pair
  lands, then the fore pair, with a moment of suspension between bounds.
- Speeds: a red deer walks about 1 to 1.5 m/s and gallops at up to about
  60 km/h in short bursts (general knowledge, not measured). The game sets
  its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.10 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.60 | 0.65 |

With the step: the body dips lightly onto each front foot, the head nods
after it, the tail sways at the walk's rhythm and the ears bounce late.
