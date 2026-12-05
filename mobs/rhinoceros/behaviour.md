# Rhinoceros: behaviour

## Summary

- A huge, short-sighted grazer that keeps its long head low, crops grass with its square lips, and charges horn-first when startled or cornered.
- Animations: walk, trot, run, idle, graze, alert, charge (a warning, then a heavy gallop), attack (the horn toss), wallow, and falling asleep, sleeping and waking up.
- Reads from far by the low head with two horns, the barrel body on short pillar legs, the shoulder hump and the tube ears.
- Ears turn on their own, often in opposite directions; the tail curls up over the rump when it is alarmed or running.
- Walk: a slow lateral four-beat walk with a small swing and a heavy head nod; it trots when hurrying and gallops only to charge or flee.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- Ears: each ear turns on its own towards a sound, one forward while
  the other points back; in the alert both swing forward to the noise.
- The tail curls up over the rump when the rhino is alarmed, trots or
  charges, as real rhinos do; at rest it hangs and swishes at flies.
- Alert: head lifts to about level, turns towards the noise, a sharp
  snort with a head jerk; it holds, then calms or runs.
- Charge: a short warning first (head low, a snort, a stamp of one
  front foot), then a straight gallop with the horn forward. The upward
  toss of the head at contact is the `attack`. Many real charges are mock
  charges that stop short; whether it hits is the mod's AI.
- Wallow: it kneels on its front legs, sinks down, lies on one side
  and rubs, then gets up front first. Real rhinos do not roll onto
  their back; to coat the other side they get up and lie down again.
- Grazing: head on the ground, slow sideways sweeps and chewing nods,
  a step now and then; no jaw part.
- Sleep: it lies down on its belly, front knees first, the chin on the
  ground, and gets up front first, as in the wallow. Blinking and the shut
  eyes of sleep are a texture swap (`rhinoceros_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `idle` | standing | `body` breathing; `ear_left` and `ear_right` turning separately; `tail` swish; a small `head` shift |
| `graze` | standing on grass, at random | `head` down to the ground, sideways sweeps, chewing nods; ears turn |
| `alert` | a player comes close | `head` up and towards the noise, snort jerk; both ears forward; `tail` curls up |
| `charge` | startled or cornered | warning: `head` low, snorts, `front_leg_right` stamps; then gallop with four legs, `body` pitch, `tail` up |
| `attack` | in reach of the target | `head` drops, then tosses up with the horn |
| `wallow` | standing in mud or water, at random | front legs fold, `body` lowers and rolls onto its left side, rubs; legs fold and paddle; back up front first |
| `trot` | hurrying | four legs in diagonal pairs; `tail` curled up, `head` up |
| `run` | chasing and fleeing | four legs gallop; `body` rocks, ears back, `tail` up |
| `fall_asleep` | at night | front legs fold, then hind; `body` sinks onto the belly, `head` to the ground |
| `sleep` | asleep | `body` and `head` breathe, an ear flick |
| `wake_up` | in the morning | `head` looks round; front legs first, then hind; `head` shakes |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: a trot; the charge: a gallop.
- Speeds, from what I know of white rhinos (not measured here): walk
  about 1 block/s, walk to trot near 1.5-2 blocks/s, trot to gallop
  near 4-5 blocks/s, a charge up to about 11 blocks/s. The game sets its
  own speeds. The gallop's footfall order I will take from footage in
  the animation stage; I am not sure of it.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body dips a little onto each front foot, the heavy
head nods late after each front footfall, the belly and shoulder hump
roll slightly side to side, the ears and tail swing late and small.
