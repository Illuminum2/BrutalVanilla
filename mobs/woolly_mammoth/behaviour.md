# Woolly mammoth: behaviour

## Summary

- A huge, shaggy herd animal of the cold steppe, led by an old cow, that clears snow with its tusks and pulls up grass with its trunk.
- Animations: walk, run, charge; breathe and sway; graze, sniff, warn, attack, sleep; the gesture tail_swish.
- It reads from far by the high domed head, the shoulder hump with the back falling to the hips, the long curved tusks and the hair skirt.
- A threat first gets the warning (ears out, head and tusks up, a trumpet); only if that is ignored does it charge and hook with the tusks.
- Walk: the elephant's slow lateral four-beat walk, about 1.5 blocks per second; no trot or gallop, the run is a fast amble.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The build and the clips start from the African bush elephant
  (`mob/african_bush_elephant`), with the same trunk chain
  (`trunk_1` at the face to the tip) and pivots.
- Grazing: the tusks' worn undersides suggest they swept snow off the
  grass. `graze` is a sideways sweep of the head with the tusks low, then
  the trunk wraps, pulls and brings the grass to the mouth (the loop).
- The ears are small (heat loss): no cooling flap. Held out in the warning
  they barely change the outline, so the warning reads by the head and
  tusks raised and the trunk thrown up.
- Trumpeting is part of `warn` now; a `trumpet` of its own and dusting
  with snow (as the elephant's `douse`) are planned.
- Sleep as the elephant: mostly standing, lying on its side now and then;
  `sleep` is the lying one, on the belly as the other large animals.
- The herd closing round the calves is the mod's AI. The hair skirt,
  ears, trunk tip and tail follow the body late. Blinking is a texture
  swap.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls side to side; `head` nods; `trunk_*` swings; `skirt`, `ear_left`, `ear_right`, `tail` late |
| `run` | fleeing, hurrying | four legs faster in the walk's order; `head` up; `trunk_*`, `skirt`, `tail` late |
| `charge` | after an ignored `warn` | the run's legs; `head` low, tusks forward; `trunk_*` curled under; ears back |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts and nods; `trunk_*` tip swings |
| `tail_swish` | at random (gesture) | `tail` to one side and back |
| `graze` | on grass or snow | `head` sweeps sideways, tusks low; `trunk_*` wraps, pulls, curls to the mouth (the loop) |
| `sniff` | at random, a player or predator near | `trunk_*` rises in an S and works the air; `head` lifts a little |
| `warn` | player or predator close | `ear_left`, `ear_right` out; `head` up; `trunk_*` thrown up; a step forward, head shake (the loop) |
| `attack` | the hit | `head` drops, then hooks the tusks forward and up; `trunk_*` curls away |
| `sleep` | resting | `body` sinks hind end first onto its belly, trunk out on the ground; slow breathing (the loop); front up first |

## Gait

- Walk: lateral sequence (hind foot, then the front foot of the same
  side), about 1.5 blocks per second. Like elephants it never trots or
  gallops: faster, the walk becomes a fast amble in the same order, duty
  factor below 0.5 but never all feet off the ground, up to about 6
  blocks per second; the run from about 2.5. Estimates from elephant gait
  studies; the mammoth's own are unknown.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body rolls over the planted side, the head nods after
each front footfall (the idea's nodding walk), trunk, skirt and tail
swing late.

## Forms and coats

- Sexes: the bull is much taller (about 3.4 m against 2.8 m at the
  shoulder), with a higher hump and far longer, crossing tusks: form
  `male` (the main model is the cow).
- Old: worn, broken tusks, a grey face, a thin coat: form `old`.
- Young: calves were in every herd (frozen calves such as Lyuba show a
  big head, short trunk, no tusks, fluffier hair): form `young`.
- Season: a long winter coat shed in spring: coat `moult`.
- Morphs: frozen hair runs from near-black to light brown, and a gene for
  light hair is known: coats `dark` and `pale`.
- Place, juvenile at full size: nothing known: no coat.
