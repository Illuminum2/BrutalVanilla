# Addax: behaviour

## Summary

- A pale desert antelope that walks slowly over the dunes and rests in the shade through the heat; it reads by the long, twisted horns, the brown forehead tuft and the white X on the face.
- Animations: walk, trot, run, graze and sleep; standing is the ambients `breathe` and `sway` with the gestures `ear_flick` and `tail_swish`.
- It is slow for an antelope: it hurries off at a trot and gallops only when pressed hard.
- It sleeps lying down with its legs folded under it, front knees first, as cattle and goats do.
- Walk: a calm four-beat walk up to about 1 block per second; trot to about 3, gallop above that.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the adult male. Both sexes carry horns of 2-3 loose
  twists, 70-85 cm in the male (about two thirds of the body length),
  swept back and up from the forehead; horn is bone, so it never bends.
- Eating: it is a grazer of desert grasses, so it eats with `graze`
  (head down, tug, chew), not `eat_ground`, which is for meat-eaters.
- Lying down: it drops onto its front knees, then lowers the rump; legs
  folded under, head up or the chin on the ground. Up again rump first,
  then the front legs, a stretch and a shake of the head.
- Herds of 5-20 drift slowly in a loose line; walking in line is the
  mod's AI, not an animation.
- Ears, the tufted tail and the neck mane follow the body late and small.
- Blinking is a texture swap (`addax_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | hurrying away | four legs on diagonals; `body` bounces; `head` steady; `tail` up a little |
| `run` | fleeing hard | four legs at a gallop; `body` pitches; `neck` and `head` stretch forward; ears back |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | standing (ambient) | `head` drifts to each side and nods; ears late |
| `ear_flick` | now and then (gesture) | one ear flicks back |
| `tail_swish` | now and then (gesture) | `tail` swishes to one side |
| `graze` | eating grass | `neck` and `head` down, feet planted; `head` tugs and chews (the loop); up again |
| `sleep` | resting in the heat or at night | front legs fold, then hind legs; `body` down; `neck` and `head` lower; slow breathing and an ear twitch (the loop); rump up, front legs up, stretch, head shake |

## Gait

- Walk: a lateral-sequence walk (hind foot, then the front foot of the
  same side), up to about 1 block per second.
- Trot: diagonal pairs together, about 1.5-3 blocks per second; its
  usual way to get away.
- Run: a gallop above about 3.5 blocks per second, used rarely. Each
  foot down 25 % of the cycle, a stride of 2.3 blocks in 0.333 s, 3
  strides a second at the plan's 6.9 blocks/s (#253).
- Speeds and duty factors are estimates: no measured speeds exist; the
  literature only calls its movements slow.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the head nods a little after each front footfall, the body
rolls slightly, and the tail swings late.

## Forms and coats

- Sexes: both horned and coloured alike; the female is smaller with
  somewhat shorter horns. Size alone is not a form, so no `female`.
- Old: no visible sign of age. No `old`.
- Season: yes. Summer almost white to sandy; winter grey-brown with long
  brown hair on head, neck and shoulders, legs and rump staying white.
  The coat `winter`.
- Colour morphs: none known. No morph coat.
- Place: the few wild herds look alike. No place coat.
- Full-sized young: look like adults. No `juvenile`.
- Young: yes, a calf follows the herd: sandy, a larger head, longer legs
  for its size, no horns. The form `young`.
