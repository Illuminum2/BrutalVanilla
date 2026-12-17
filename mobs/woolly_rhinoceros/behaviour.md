# Woolly rhinoceros: behaviour

## Summary

- A shaggy, short-legged Ice Age rhino that carries its head lower than any living rhino and sweeps snow aside with its long, flat front horn to graze.
- Animations: walk, trot, run, charge, breathe, sway, graze (the snow sweep), alert, warn, attack (the horn hook), sleep, and the gestures ear_flick and tail_swish. A charge is warn, then the charge, then attack.
- Reads from far by the very long forward-sweeping horn, the high furred shoulder hump, the low head and the fur hanging under the belly and legs.
- Small ears and a short tail, both mostly hidden in fur; the fur sways late after every step.
- Walk: a slow lateral four-beat walk with a small swing and a deep head nod; it trots when hurrying and gallops only to charge or flee.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- Head carriage: the skull is built to hang low (raised back of the
  skull, the hump's muscles), so at rest the nose is about a head's
  height above the ground, lower than the white rhino's.
- Snow sweep: the front horn's underside is worn flat on fossils, from
  sweeping side to side along the ground. In `graze` the head swings
  low left and right two or three times, then crops; no jaw part.
- Alert and charge as in living rhinos: it sees poorly, so it lifts its
  head to the noise and snorts. The charge is `warn` (head low, a snort,
  a front foot stamps), the `charge`, then the `attack`, an upward hook
  of the horn. The `charge` differs from the `run`: the head is held
  fixed and low with the horn level and pointing forward instead of
  rising and falling with the stride, the ears flat.
- No wallow: living rhinos wallow in warm mud; nothing shows the woolly
  rhino did on frozen steppe.
- Sleep: down on the belly, front knees first, chin on the ground; up
  front first, then a head shake. Blinking is a texture swap.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and roll; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | hurrying | four legs in diagonal pairs; `head` steadier, `tail` up |
| `run` | chasing, fleeing | four legs gallop; `body` rocks; `head` rises and falls with the stride; ears back, `tail` up |
| `charge` | the rush at a threat, after `warn` | four legs gallop; `body` rocks less; `head` fixed low, horn level; ears flat, `tail` up |
| `breathe` | always (ambient) | `body` widens and settles, one breath in 2.5 s |
| `sway` | always (ambient) | `head` drifts slowly side to side, low |
| `ear_flick` | at random (gesture) | one ear, back and out |
| `tail_swish` | at random (gesture) | `tail`, to one side and back |
| `graze` | on grass or snow, at random | `head` down; sweeps left and right along the ground; cropping nods (the loop); up again |
| `alert` | a player comes close | `head` up, two snort jerks, still (the loop); ears forward; `tail` up |
| `warn` | startled or cornered, before a charge | `head` low, snorts, `front_leg_right` stamps (the loop); ears back |
| `attack` | in reach of the target | `head` drops, then hooks up with the horn |
| `sleep` | at night | front legs fold, then hind; `body` onto the belly, `head` to the ground; slow breathing, an ear flick (the loop); up front first, head shake |

## Gait

- Walk: lateral sequence (hind foot, then the same side's fore foot), as
  in all living rhinos. Hurrying: a trot; charge and flight: a gallop.
- Speeds are not known for an extinct animal; from living rhinos, scaled
  for its shorter legs: walk about 1 block/s, walk to trot near
  1.5 blocks/s, trot to gallop near 4 blocks/s; the charge is the same
  gallop. The game sets its own.
- The `run` gallop: hind feet down at 0.00 and 0.12, fore feet at 0.48 and
  0.60, each down 28 % of the cycle, swing 26; 2.333 blocks per 0.32 s
  (7.3 blocks per second, the plan speed; re-timed in #253). The `charge`
  keeps its own timing (35 %, swing 21, 0.5 s).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body dips onto each front foot, the low head nods
late after each front footfall, the hump rolls a little side to side,
the ears and tail swing late and small.

## Forms and coats

- Sexes: little known; males were probably larger, horns of both sexes
  long. Size alone is not a form: no `female`.
- Old: the front horn grows longer and is worn flatter: the form `old`.
- Season: a thinner summer coat is likely but not shown by any find: not
  made.
- Colour morphs: unknown from finds: none.
- Place: no known regional looks: none.
- Full-sized young look: none known: no `juvenile`.
- Young: the frozen calf "Sasha" (Yakutia) had a short body, long fluffy
  reddish-blond fur and only a nub of a horn: the form `young`.
