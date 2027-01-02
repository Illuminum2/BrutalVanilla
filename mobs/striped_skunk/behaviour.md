# Skunk: behaviour

## Summary

- A small, slow, fearless black-and-white forager that shuffles about at dusk, nose down, digging for grubs.
- Animations: walk, run, breathe, sniff, eat_ground, sleep, warn and spray; the warning and the spray are what make it a skunk.
- Reads from far by the white stripes on black, the high-arched rump and the huge bushy tail.
- The tail sways and lags the body in every step, bristles and fans when it warns; the nose works in quick nods while it sniffs.
- Walk: a slow lateral-sequence shuffle on short legs, rump bobbing; a clumsy gallop when it hurries.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The hind legs are longer than the front legs and the back is arched,
  so the rump stands higher than the shoulders; the head is carried low.
- In the walk and at rest the tail is carried low out behind, not
  over the back (unlike the concept image); it goes up only to warn or
  spray, so raising it reads as a change. Like the red squirrel's, it
  is a chain of three sections, `tail`, `tail_mid`, `tail_tip`.
- Warning: it faces the threat, stamps both front feet in turn, may make
  a short false charge and stops, tail up with the hair standing on end.
  Handstands are the spotted skunk's, not this one's.
- Spraying: a striped skunk does not turn its back fully. It bends its
  body into a U, so the head and the raised rear both face the threat,
  and it looks at it while it sprays.
- Digging: quick scratches with the long front claws, then the snout
  pushes into the hole.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls and the rump bobs; `chest` and `head` follow, the head nods a little; `tail`, `tail_mid`, `tail_tip` sway late |
| `run` | hurrying (fleeing, chasing) | four legs in a half-bound; `body` rocks once a bound; `head` held against it; `tail`, `tail_mid`, `tail_tip` stream out behind, rippling |
| `breathe` | always (ambient) | `waist` widens and narrows, one breath a second |
| `sniff` | now and then (gesture) | `head` dips to the ground, quick nods |
| `eat_ground` | eating | `head` only: down, then nosing, bites, chewing (the loop), up |
| `sleep` | sleeping, in the den | the whole body: down on the belly, legs drawn in, `waist` and `chest` bend round to the left, the tail sweeps round that side on the ground, its white end at the nose; slow breathing on `waist` (the loop); wakes, gets up, stretches (`chest` low, front legs forward), shakes |
| `warn` | a player comes close | front legs stamp in turn and `body` hops once, in place (the loop); `head` up at the threat; `tail`, `tail_mid`, `tail_tip` rise into a plume, each a little wider (scale) |
| `spray` | the warning is ignored | `waist` and `chest` bend towards a U (30 and 35 degrees, the front legs turning with the chest); `tail`, `tail_mid`, `tail_tip` straight up; `head` looks back at the threat (the loop: held while it sprays) |

The U bend needs the body in three parts, like a neck between head and
body in other mobs: `body` (rump, carrying the hind legs and tail), a
short `waist` hinged on it, and `chest` hinged on the waist (shoulders,
carrying the head and front legs). A full U would push the chest into the rump on this short body, so the body bends 65 degrees and the head looks back another 35.

## Gait

Walking speed: a slow lateral-sequence walk, about 0.6 blocks per
second. From about 1.5 blocks per second it breaks into a clumsy gallop
(near a half-bound), at most about 4 blocks per second. The speeds are
general knowledge, not measured; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.75 | 0.65 |

Run (the clumsy gallop, near a half-bound), 0.24 s a bound of 0.93 blocks,
about 4 bounds a second at the plan's 3.9 blocks/s (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.25 |
| `hind_leg_right` | 0.05 | 0.25 |
| `front_leg_left` | 0.45 | 0.25 |
| `front_leg_right` | 0.55 | 0.25 |

The duty factors are a guess for a slow walk and a gallop. In the walk, with the step: the body
rolls toward the planted hind leg, the rump bobs twice per cycle, the
head nods slightly, the tail swings side to side half a beat late.
