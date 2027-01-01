# Dire wolf: behaviour

## Summary

- A heavy pack wolf that trots with the head low, lopes after large prey and stands its ground: it stares, bares its teeth and growls before it bites.
- First version: walk, trot, run, the ambients `breathe` and `sway`, the gestures `ear_flick` and `sniff`, then attack, warn, howl, eat_ground and sleep; `shake` comes later.
- Reads as a bigger, heavier grey wolf: broad head and muzzle, thick ruffed neck, deep chest, sturdy legs a little short for its size, a lower jaw of its own for the bite, the snarl and the howl.
- Walk: a lateral four-beat walk below about 1.5 blocks per second, a diagonal trot (its usual travelling gait) up to about 4, then a lope, a slow rotary gallop.

## Behaviour

What the idea leaves open, and where the real animal differs:

- No grey wolf mob exists in the repository yet, so `build.py` starts from scratch with wolf proportions from the references, never from vanilla's wolf.
- It lived in the Americas south of the ice sheets (rare north of about 42° N), not on the tundra or the ice edge: open plains and woodland, cool rather than arctic.
- Its legs were proportionally shorter and sturdier than a grey wolf's and its skull larger with a stronger bite: an ambusher and grappler of large prey more than a long-distance runner. So the run is a lope; the trot carries it far.
- The lower jaw is a part of its own (`jaw`, hinged under the ear): open for the bite, the snarl in `warn` and the howl.
- Howling is done standing here, muzzle raised about 45°, jaw a little open; wolves also howl sitting, but box legs without knees sit badly.
- The tail hangs low at rest, rises level in `warn` and droops further when it sleeps.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly | four legs; `body` small roll; `head` nods a little; `tail`, ears follow |
| `trot` | travelling, following the pack | legs in diagonal pairs; `head` low and steady; `body` level; `tail` straight out behind |
| `run` | chasing, fleeing | rotary gallop: legs, `body` pitches, `head` low and forward, ears back, `tail` out |
| `breathe` | always (ambient) | `body` swells and settles |
| `sway` | always (ambient) | `head` drifts and nods |
| `ear_flick` | at random (gesture) | one ear back and up again |
| `sniff` | at random, near prey (gesture) | `head` lifts, two or three small nods |
| `warn` | a player near the pack or its kill | `head` lowered, ears back, `jaw` drops a little (bared teeth); `body` leans forward on braced front legs, `tail` level; loop: the held stare with a growl twitch of the head |
| `attack` | the hit | `body` lunges, `head` forward, `jaw` wide then shut, then a pull back on braced legs |
| `howl` | at night, the pack calling (new name) | `neck` and `head` up to about 45°, `jaw` open, ears back; `body` sits back a little; loop: one long howl with a slow rise of the head |
| `eat_ground` | eating a kill | `neck` slides out of the chest, `head` down in front of the forepaws, `jaw` opens and tears with a pull back (loop), braced front legs |
| `sleep` | night, resting | lies down curled, `head` on the forepaws, `tail` round; loop: slow breathing, an ear twitch; gets up stretching |

## Gait

- Walk: lateral-sequence four-beat walk, as every canid. Trot: diagonal pairs, the wolf's usual travelling gait. Run: a rotary gallop, slow (a lope), each foot down about 30 % of the cycle.
- Speeds, from the grey wolf (the dire wolf's are unknown): walk about 1.2 m/s, trot 2 to 3.5 m/s, gallop to 15 m/s over short distances; with 1 block = 1 m: walk below 1.5 blocks/s, trot up to about 4 blocks/s, run above. The game sets its own speeds.

Walk:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

Trot (diagonal pairs together; duty about 0.45, from wolf footage in general, not measured):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left`, `front_leg_right` | 0.00 | 0.45 |
| `hind_leg_right`, `front_leg_left` | 0.50 | 0.45 |

With the step: in the walk the head nods once per front step and the shoulders roll a little; in the trot the head and back stay almost still (the trot is level) and the tail hangs straight out; in the lope the back flexes and the head dips with each front landing.

## Forms and coats

- Sexes: alike, males a little larger; size alone is not a form. Not made.
- Old: a grey muzzle, scars, a torn ear and a heavier head, as in old wolves. `old` made.
- Season: canids moult into a thicker, paler winter coat. `winter` made.
- Morphs: the real colour is unknown; grey wolves show near-black animals in woodland. `dark` made, as the idea asks.
- Place: the idea's `snow` (pale, snowy steppe) is left out: the dire wolf did not live in the snowy north, and `winter` covers the cold season (note 1).
- Full-sized young: look like adults. Not made.
- Young: pups are met at dens, with a short broad muzzle, round ears and big paws. `young` made.

## Contributor decisions

- Note 4: a white main coat after the contributor's photo, instead of the idea's grey-brown coat darker than a grey wolf's; the real colour is unknown, but a white wolf stands closer to vanilla's pale wolf, so the size, head and ruff must carry the difference.
