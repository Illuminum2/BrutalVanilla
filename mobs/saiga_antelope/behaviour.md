# Saiga antelope: behaviour

## Summary

- A slim, nervous steppe antelope that grazes in herds and reads from far by its swollen, drooping nose and, in the male, pale ringed horns.
- Animations: walk, trot, run, graze and sleep; standing is the ambients `breathe` and `sway` with the gestures `ear_flick` and `tail_swish`.
- Its own motion is `leap`: when alarmed it springs high off all four legs, then gallops away with the head held low.
- The nose is a part of its own and swings a little late behind the head in every motion.
- Walk: a four-beat walk up to about 1.2 blocks per second, a head-low trot to about 4, a gallop above that.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the adult male: lyre-shaped, wax-coloured horns with
  rings (28-38 cm, so about 5 texels), nearly upright and slightly forward.
- The nose is a soft proboscis that hangs over the mouth. It is a group
  `nose` pivoted at the top of the snout; it lags the head. It never moves by itself.
- Eating: the idea says `eat_ground`, which the vocabulary keeps for
  meat-eaters. A saiga crops grasses, herbs and low shrubs, so it is
  `graze`.
- Leap: a stiff-legged spring straight up, the head held level, then it
  lands on all four and runs on. How often real saigas do this is not
  clear from the references; it is kept from the idea.
- Run: the head is held low and forward, the ears back; it flees across
  open ground, never up rocks.
- Sleep: the chest goes down first with the forelegs reaching forward, then the rump. It lies on its
  belly, the legs forward along the ground, the chin forward as the calf in the references does.
- Blinking is a texture swap (`saiga_antelope_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nods; `nose`, ears, `tail` follow |
| `trot` | hurrying | four legs on diagonals; `head` low; `nose` bounces |
| `run` | fleeing | four legs at a gallop; `body` pitches; `head` low and forward; ears back; `tail` up |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | always (ambient) | `head` drifts and nods; `nose` late |
| `ear_flick` | now and then (gesture) | one ear flicks back |
| `tail_swish` | now and then (gesture) | `tail` flicks to the side |
| `graze` | eating plants | `body` dips, `neck` turns down at the chest and `head` hangs ahead of the forelegs, feet planted; `jaw` opens, `head` tugs once, `nose` late (the loop) |
| `sleep` | going to sleep, asleep, waking | forelegs, then hind legs forward; `body` down; `neck` and `head` last; `body` one slow breath (the loop); `head` up, `neck` looks round; hind legs, then forelegs (the hurry stretch) |
| `leap` | alarmed | all four legs crouch and push off together; `body` up and down; `head` level; `nose`, ears, `tail` late |

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), up to about 1.2 blocks per second.
- Trot: diagonal pairs together, from about 1.2 to 4 blocks per second.
- Run: a transverse gallop above about 4 blocks per second (the real
  animal reaches about 80 km/h). Speeds and duty factors are estimates.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.60 |
| `front_leg_left` | 0.25 | 0.60 |
| `hind_leg_right` | 0.50 | 0.60 |
| `front_leg_right` | 0.75 | 0.60 |

With the step: the head nods once a stride, the nose
swings late, the short tail barely moves.

Gallop (`run`), swing 36 degrees; the short duty gives a 2.8 block
stride, so the clip travels the plan's 10.3 blocks/s (#253) at 3.6
strides a second. The body rocks once a stride and the neck turns against
it, so the head stays level:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.24 |
| `hind_leg_right` | 0.10 | 0.24 |
| `front_leg_left` | 0.45 | 0.24 |
| `front_leg_right` | 0.55 | 0.24 |

## Forms and coats

- Sexes: only males have horns, and their nose is larger. Made: `female`.
- Old: no clear sign of age at a few blocks. Not made.
- Season: the winter coat is thick and near-white with a neck mane. Made: `winter`.
- Morphs: none known. Not made.
- Place: the Mongolian saiga is smaller with shorter horns, a size and
  horn difference the game can scale; not made.
- Juvenile: young look like adults once full-sized. Not made.
- Young: calves are seen in spring herds, hornless with a short nose, a
  larger head and long legs. Made: `young`.
