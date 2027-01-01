# Rhinoceros: behaviour

## Summary

- A huge, short-sighted grazer that keeps its long head low, crops grass with its square lips, and charges horn-first when startled or cornered.
- Animations: walk, trot, run, breathe, sway, graze, alert, warn (the snort and stamp before a charge), attack (the horn toss), wallow, sleep, and the gestures ear_flick and tail_swish. A charge is warn, then the run, then attack.
- Reads from far by the low head with two horns, the barrel body on short pillar legs, the shoulder hump and the tube ears.
- Ears turn on their own, often in opposite directions; the tail curls up over the rump when it is alarmed or running.
- Walk: a slow lateral four-beat walk with a small swing and a heavy head nod; it trots when hurrying and gallops only to charge or flee.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- In the wild cows are together with their calves; bulls live alone, half
  of them old (shares are estimates).
- Ears: each ear turns on its own towards a sound, one forward while
  the other points back; in the alert both swing forward to the noise.
- The tail curls up over the rump when the rhino is alarmed, trots or
  charges, as real rhinos do; at rest it hangs and swishes at flies.
- Alert: head lifts to about level, turns towards the noise, a sharp
  snort with a head jerk; it holds, then calms or runs.
- Charge: a short warning first (head low, a snort, a stamp of one
  front foot: `warn`), then a straight gallop with the horn forward (the
  `run`). The upward toss of the head at contact is the `attack`. Many
  real charges are mock charges that stop short; whether it hits is the
  mod's AI, which puts the three clips in order.
- Wallow: it kneels on its front legs, sinks down, rolls onto one side
  with the legs stretched out, lies there and rubs a little, then gets
  up front first. Real rhinos do not roll onto
  their back; to coat the other side they get up and lie down again.
- Grazing: head on the ground, slow sideways sweeps and chewing nods,
  a step now and then; no jaw part.
- Sleep: it lies down on its belly, front knees first, the chin on the
  ground, and gets up front first, as in the wallow. Blinking and the shut
  eyes of sleep are a texture swap (`white_rhinoceros_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | hurrying | four legs in diagonal pairs; `tail` curled up, `head` up |
| `run` | chasing, fleeing, the rush of a charge | four legs gallop; `body` rocks, ears back, `tail` up |
| `breathe` | always (ambient) | `body` widens and settles, one breath in 2.5 s |
| `sway` | always (ambient) | a small slow drift and nod of the `head` |
| `ear_flick` | at random (gesture) | one ear, back and out |
| `tail_swish` | at random (gesture) | `tail`, to one side and back |
| `graze` | on grass, at random; also while walking | `head` down to the ground, sideways sweeps, chewing nods (the loop); ears droop |
| `alert` | a player comes close | `head` up, two snort jerks, then still (the loop); both ears forward; `tail` curls up. The game turns the head towards the noise |
| `warn` | startled or cornered, before a charge | `head` low, snorts, `front_leg_right` stamps (the loop); ears back, `tail` up |
| `attack` | in reach of the target | `head` drops, then tosses up with the horn; ears, `tail` |
| `wallow` | standing in mud or water, at random | front legs fold, `body` lowers and rolls onto its left side, legs stretched out; it rubs, the upper legs kicking (the loop); back up front first |
| `sleep` | at night | front legs fold, then hind; `body` sinks onto the belly, `head` to the ground; breathing and an ear flick (the loop); `head` looks round; front legs first, then hind; `head` shakes |

Each ear turning on its own towards a sound is the game's, not a clip.

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: a trot; the charge: a gallop.
- Speeds, from what I know of white rhinos (not measured here): walk
  about 1 block/s, walk to trot near 1.5-2 blocks/s, trot to gallop
  near 4-5 blocks/s, a charge up to about 11 blocks/s. The game sets its
  own speeds. The gallop's footfall order I will take from footage in
  the animation stage; I am not sure of it.
- The `run` gallop: hind feet down at 0.00 and 0.12, fore feet at 0.48 and
  0.60, each down 28 % of the cycle, swing 33; 3.2 blocks per 0.41 s
  (7.8 blocks per second, the plan speed); the neck holds the head steady,
  one small nod a stride.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body dips a little onto each front foot, the heavy
head nods and swings late, once a stride, the body
rolls slightly side to side, the ears and tail swing late and small.
