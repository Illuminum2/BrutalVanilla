# Common hippopotamus: behaviour

## Summary

- A huge barrel on short legs that spends the day in rivers and lakes, eyes, ears and nostrils just above the surface, and comes out at night to graze.
- First version: walk, swim (bouncing along the bottom), run, breathing and sway, an ear flick, graze, sleep, and the threat: warn (the huge yawn, the jaw gaping about 100 degrees) and attack (a gaping bite).
- Reads from far by the long low body, the massive square muzzle with eyes, ears and nostrils on top of the head, and the pink in the skin folds.
- The lower jaw is a part of its own for the yawn, the bite and chewing; the small ears flick fast, the short flat tail swishes.
- Walk: the hippo keeps one diagonal footfall at every speed, a slow diagonal walk of about 1 m/s and a trot with a short flight phase, up to a reported 30 km/h.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The idea's "eat_ground" is `graze`: the vocabulary keeps `eat_ground` for
  meat-eaters, and a hippo crops grass with its broad horny lips, head down,
  walking slowly on as it eats.
- The idea's "idle" is `breathe` and `sway` plus `ear_flick`: after
  surfacing a hippo flicks its ears fast to throw off water.
- The yawn is a threat, not tiredness: head up, jaw dropped as far as it
  goes, held, then shut. It is `warn`; the bite (`attack`) opens the jaw
  wide and drives the head forward.
- Charging boats and people is the `run` with the mod's AI; it looks the
  same, so no `charge`.
- In water it does not swim but walks and bounces along the bottom, and
  surfaces at least every six minutes. Staying submerged with eyes and
  ears out is the mod's job (the mob sinks to its eye line), not an
  animation; the bouncing gait along the bottom is `swim`.
- It sleeps in the water or lying on its belly on a bank, legs folded or
  stretched, the chin on the ground.
- Dung showering (the tail spins while it defecates) is left out.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls and bobs; `head` small nod; `tail` swings late |
| `swim` | moving under water | four legs in slow long steps, each push a float; `body` rises and sinks; `head` level |
| `run` | fleeing, the charge | four legs in a trot with a flight phase; `body` heaves; `head` low and forward |
| `breathe` | standing | `body` swells and settles |
| `sway` | standing | `head` drifts and nods slowly |
| `ear_flick` | at random, after surfacing | `ear_right` or `ear_left` flicks back and forth fast |
| `graze` | on grass at night | `head` down, `jaw` crops and chews, head up |
| `sleep` | day, resting | legs fold, `body` down on the belly, `head` and chin down; slow breathing; up front end first |
| `warn` | player near, near water | `head` up, `jaw` drops about 100 degrees, held (the loop), shuts |
| `attack` | the hit | `jaw` opens, `head` lunges forward and snaps shut |

## Gait

- A study of hippos on land found them using diagonal couplets at every
  speed: a walk where each hind foot lands just before the opposite
  forefoot, and a trot with a short flight phase at the top speeds
  (Wikipedia: "hippos trot ... can reach an airborne stage"). Walking
  about 1 m/s (not sourced); the trot (`run`) from about 2 m/s (not
  sourced); up to 30 km/h reported but not confirmed (Wikipedia).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_right` | 0.08 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_left` | 0.58 | 0.70 |

Trot (`run`), the diagonals together; the duty factor is a guess, shortened
from 0.42 so the stride (2.66 blocks in 0.42 s) plays near the plan's
6.3 blocks/s (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.30 |
| `front_leg_right` | 0.02 | 0.30 |
| `hind_leg_right` | 0.50 | 0.30 |
| `front_leg_left` | 0.52 | 0.30 |

`swim`: the same diagonal order as the walk, slower and with long
suspended phases after each push, as in footage of hippos on a river bed
(not measured; the duty factor will be lower than the walk's). The
game plays it by time, 0.88 s a cycle with swing 22 and duty 0.35: at
the plan's 1.9 blocks/s the pushing feet move back past the body as
fast as the game moves it (#253). That cycle is quicker than the walk's
1.2 s because the plan swims faster than it walks; a longer swing to
slow it pushes the legs deeper into the body.

With the step: the barrel body rolls onto each supporting diagonal, the
head nods a little after the forefoot, the tail swings late and small.

## Forms and coats

Checked against en.wikipedia.org "Common hippopotamus" (read
2026-12-09); "not sourced" marks general knowledge.

- **Sexes:** not sexually dimorphic: cows and young bulls are almost
  indistinguishable in the field; bulls are only a little heavier. Size
  alone is not a form; not made.
- **Old:** not sourced: old bulls carry many pale scars from fights and
  heavier jowls over the canine roots. The form `old`, from the idea.
- **Season:** no seasonal coat; not made.
- **Morphs:** pink (leucistic) hippos are extremely rare; not made.
- **Place:** no difference between places on the page; not made.
- **Juvenile:** a full-sized young looks like an adult; not made.
- **Young:** calves are born at about 50 kg and 127 cm (Wikipedia), and
  follow the mother on land and in water. Not sourced: a larger head and
  shorter muzzle, short legs, pinker skin. The form `young`, from the idea.
- The pygmy hippopotamus is a species of its own: a mob idea of its own,
  not a form. The red "blood sweat" is a condition: not for now.
