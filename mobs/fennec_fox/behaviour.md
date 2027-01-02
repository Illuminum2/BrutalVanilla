# Fennec fox: behaviour

## Summary

- The smallest fox, cream with huge ears, that trots lightly over the sand at night and digs its den by day.
- Its own motions: it freezes and listens with the ears forward, then pounces in a high arc on prey under the sand and digs it out fast.
- Reads from far by the ears (each about as long as the head), the short pointed muzzle, the dark eye stripes and the bushy black-tipped tail.
- Ears flick and the tail swishes (gestures); no `sway`, as a small animal holds still; turning the ears and head to a sound is the game's; blinking is a texture swap.
- Walk: a quick lateral four-beat walk, 18 degrees of leg swing (more made the fore and hind legs overlap); run is a light half-bound, the tail streaming out behind.

## Behaviour

What the idea leaves open, or the real animal does otherwise:

- Body and legs are slim; the back is level, the head carried at or a
  little above the back line, the ears upright and slightly spread.
- Prey (insects, lizards, jerboas) is found by ear under the sand: the
  fox stops, tips the head, then jumps up and forward and lands nose
  first. Pounce and dig often follow each other; they stay two clips.
- Digging: both forepaws scrape in turn very fast, the sand thrown back
  under the belly; the hind legs stay planted. It is used for prey and
  for the den alike.
- It eats what it caught on the ground (`eat_ground`); it does not
  graze. Fennecs do not fight players: no attack clip.
- It sleeps curled up, the tail wrapped over the nose and paws, the ears
  folded down a little (reference `sleep.jpg`). Family groups lie in a
  pile; the game places the mobs, the clip is one fox.
- It sits like a dog (haunches down, front legs straight) when it rests
  awake; left for later.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` small roll; `head` steady; `ear_left`, `ear_right` and `tail` follow late |
| `run` | fleeing (zigzag is the game's steering) | four legs in a bound; `body` heave; `head` low; `ear_left`, `ear_right` back; `tail` straight out behind |
| `breathe` | always (ambient) | `body` widens and settles, quick (small animal) |
| `ear_flick` | at random (gesture) | one ear flicks back and returns |
| `tail_swish` | at random (gesture) | the tail swings to one side and back |
| `alert` | a sound nearby: the idea's "listen" | freezes, `head` up and tipped to one side, `ear_left`, `ear_right` forward, one front leg lifted; relaxes |
| `pounce` | prey under the sand | crouch, a high hop: hind legs push, front legs reach, `head` down on landing, `tail` swings for balance |
| `dig` | after a pounce, or at the den | `front_leg_right`, `front_leg_left` scrape in turn (loop), `head` low, `body` tipped forward, `neck` reaching, `tail` up |
| `eat_ground` | eating a catch | `neck` slides out, `head` down, quick bites and tugs (loop) |
| `sleep` | day, in the den | curls up, `tail` over the nose, ears lowered; slow breathing, an ear twitch (loop); stretches and gets up |

## Gait

- Walking speed: a lateral-sequence walk (hind foot, then the fore foot
  of the same side), as in all canids. Foxes travel mostly at a trot;
  the vanilla fox trots too. A trot clip is left for later (`[planned]`):
  with a game that has walk and run only, the walk is the clip seen most.
- Running: a bound or half-bound, hind feet landing almost together.
  I found no measured speeds for the fennec: about 0.5 m/s walking and
  near 30 km/h (8 blocks per second) in a short dash are estimates from
  other small foxes. The game sets its own speeds. The run's half-bound
  keeps each foot down 22 % of the cycle; with a 46 degree swing it
  covers 2.2 blocks a bound, so the clip travels the plan's 6.3 blocks/s
  at 2.9 bounds a second (#253); the neck evens out the body's dips.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.62 |
| `front_leg_left` | 0.25 | 0.62 |
| `hind_leg_right` | 0.50 | 0.62 |
| `front_leg_right` | 0.75 | 0.62 |

With the step: a small head nod with each front foot, the shoulders roll
a little, the ears and the tail swing late and small.

## Forms and coats

- Sexes: alike; the male is only a little larger. No form.
- Old animals: no visible change. No form.
- Season: the winter coat is a little thicker, the colour the same. No coat.
- Morphs: cream to pale fawn, no clear morphs. No coat.
- Place: no clear differences across the Sahara. No coat.
- Full-sized young: look like adults. No `juvenile`.
- Young: kits are seen at the den in spring; shorter ears, a short
  muzzle, a round head and greyer fur (`kit.jpg`). The form `young`, as the idea asks.
