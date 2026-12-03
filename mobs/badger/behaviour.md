# Badger: behaviour

## Summary

- A low, wide, wedge-shaped badger that shuffles along nose-down at dusk, sniffing and digging.
- Walk, run, idle (sniffing), eating off the ground, dig (alternating front paws), warn (fur up, head low), a lunging bite, and curling up to sleep.
- Reads from far by the black-and-white striped face on a grey wedge body, with short, thick dark legs.
- The body rolls with each step; the short tail and small ears only follow, late and small.
- Walk: a slow lateral four-beat walk with a rolling waddle, about 12 degrees of leg swing; a low bounding gallop when fleeing or charging.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The nose stays low almost all the time; the head rises only to look
  around or in the warning.
- "Backs into its burrow" is the walk played backwards by the game; no
  animation of its own.
- The warning (`warn`) is the real display: fur bristling (the body's boxes swell
  a little with `own_scale`, the legs keep their size), tail raised,
  stiff front legs, head low and forward. No extra fur parts.
- The bite is a head lunge, so no jaw part; the yawn is the nose lifted,
  for the same reason.
- It sleeps curled up. The body is one box and cannot bend, so the head
  turns 115 degrees across the chest and the tail lies round the rump to
  the same side.
- Blinking is a texture swap (`badger_blink`). The eye sits in the black
  stripe, so the swap removes the eye's highlight texel.
- Ears are small and barely move: real badgers hardly flick them.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` roll and dip; `head` low, small swing; `tail`, `ear_left`, `ear_right` follow |
| `idle` | standing | `body` breathing; `head` sniffs the ground in short nods, then looks up and turns |
| `dig` | at a burrow or foraging | `front_leg_left`/`front_leg_right` scrape down and back in turn; `body` pitched nose-down; `head` low, tucked; hind legs braced |
| `warn` | player close | `body` swells and rises on stiff legs; `head` low and forward; `tail` up; ears back |
| `run` | fleeing, charging | four legs; `body` rocks and leaves the ground; `head` level; `tail`, ears and flank fur follow |
| `eat_ground` | food on the ground | `head` down: sniffs from side to side, bites and tugs, chews; `body` tipped a little |
| `attack` | cornered | `body` and `head` gather back, lunge forward, snap down; the head shakes; front paws step back |
| `fall_asleep` | going to sleep | `body` sinks onto the belly, the rump first; `head` and `tail` curl round to the right |
| `sleep` | asleep | `body` breathes; an ear and the nose twitch |
| `wake_up` | waking | uncurls, yawns, gets up front first, stretches forward and back, shakes from head to tail |

## Gait

- Walking speed: lateral-sequence walk (a hind foot, then the fore foot
  of the same side). Hurrying: the same walk faster; real badgers trot
  on diagonals there (left out). Fleeing: a short bounding gallop (`run`),
  hind feet together, then front feet.
- Speeds: a real badger walks at roughly 0.5 to 1 m/s and trots at about
  1.5 to 2 m/s (general knowledge, not measured), so walk below about
  1 block/s, trot above. The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the wide, short-legged body rolls a few degrees towards
each planted front foot (the waddle), the head swings a little against
the roll and stays low, and the tail and ears follow late and small.

## Contributor decisions

- Model size 1.61 x 0.62 x 0.62 blocks (option B; note 7 lowered the body, the ears stand to 0.62, note 13 lengthened the tail), not the idea's 0.9 x 0.4 x 0.4, for a smoother outline and a larger striped face; concern: pig-sized, larger than a real badger next to the fox.
- The underside of the head grey, and the side stripe shown only at the eye with a white cheek and grey below (the owner's notes 25 and 27, from a painted sketch); concern: a real badger's chin and throat are black, and its stripe runs along the side of the head from the eye to the ear.
