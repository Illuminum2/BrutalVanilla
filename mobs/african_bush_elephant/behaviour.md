# African bush elephant: behaviour

## Summary

- A huge, calm herd animal that feeds with its trunk all day, fans its ears to cool, and mock-charges a player who comes too close.
- Animations: walk, run; breathe and sway; graze and browse with the trunk, sleep, warn (the mock charge), attack; the gestures ear_flap and tail_swish.
- It reads from far by its size, the long trunk, the huge ears shaped like Africa and the white tusks.
- The mock charge comes first: ears spread wide, head high, trunk up, a few steps; only then the real attack.
- Walk: a slow four-beat walk, about 1.5 blocks per second; it never trots or gallops, the run is a fast walk with no moment off the ground.

## Behaviour

What the idea leaves open, or the real animal does differently:

- In the wild cows with their calves and bulls are in herds of their own,
  about one in three of bulls (estimate).
- The main model is the adult bull, with the largest tusks.
- Feeding is done by the trunk, not the head. On the ground it wraps
  the trunk round a tuft of grass, pulls (or loosens it with a kick of a
  front foot), knocks the soil off against a leg and puts it in the
  mouth: `graze`. The idea's `eat_ground` is the vocabulary's name for
  meat-eaters; a plant-eater grazes. At a tree the trunk reaches up and
  strips leaves and twigs: `browse`.
- Ears: fanned slowly forward and back to cool, both together, more in
  the heat (`ear_flap`, a new gesture). Spread wide and held, they are a
  threat.
- The mock charge (`warn`): ears spread, head up, trunk raised or swung,
  a few steps forward, a head shake, often a trumpet. It mostly ends
  there. A real charge is different: ears pinned back, trunk curled under,
  head low (`charge`, planned).
- Attack: the head drops and the tusks hook forward and up.
- Sleep: a wild elephant sleeps mostly standing and lies down on its side
  only every few nights, for an hour or so. `sleep` is that lying sleep,
  since a standing sleep looks like standing. Which legs go down first is
  checked in footage in the animation stage.
- Drinking (the trunk sucks water and curls to the mouth, `drink`) and
  spraying water or dust over the back (`douse`) are new vocabulary
  names; planned.
- The tusks are fixed to the head; ears, trunk tip and tail follow the
  body late. Herding is the mod's AI. Blinking is a texture swap.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls side to side; `head` nods a little; `trunk_*` swings like a pendulum; `ear_left`, `ear_right`, `tail` late |
| `run` | fleeing, chasing, the rush after `warn` | four legs faster in the walk's order; `head` up, ears out; `trunk_*` and `tail` late |
| `breathe` | always (ambient) | `body` widens and settles, slowly |
| `sway` | always (ambient) | `head` drifts to each side and nods; `trunk_*` tip swings |
| `ear_flap` | at random, more in heat (gesture) | `ear_left`, `ear_right` fan forward and fall back |
| `tail_swish` | at random (gesture) | `tail` to one side and back |
| `graze` | at grass | `trunk_*` curls, pulls, knocks, curls to the mouth (the loop); `head` dips a little; `front_leg_right` kicks now and then |
| `browse` | at leaves above the ground | `head` up; `trunk_*` reaches up, pulls and strips, back to the mouth (the loop) |
| `warn` | player close | `ear_left`, `ear_right` spread; `head` up; `trunk_*` raised; `body` a step forward; head shake (the loop) |
| `attack` | the hit itself | `head` drops, then hooks up; `trunk_*` curls out of the way; ears late |
| `sleep` | resting | `body` sinks onto its side, legs out; slow breathing, an ear twitch (the loop); rocks up onto the chest, front up first |

The trunk is a chain of segments (`trunk_1` at the face to the tip), each
pivoting at its root so it can curl.

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), about 1.5 blocks per second.
- Elephants never trot or gallop. Faster, the walk turns smoothly into a
  fast amble in the same order, the duty factor falling below 0.5 but
  never with all four feet off the ground; `run` is that, up to about
  6 blocks per second. There is no sharp switch; from about 2.5 blocks
  per second the run is used. As built: a stride of 3.28 blocks in
  0.63 s, the plan's 5.2 blocks per second (#253).
- Speeds and duty factors are estimates from published elephant gait
  studies, not exact.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body rolls over the planted side, the head nods
slightly after each front footfall, the trunk and tail swing late.

## Forms and coats

- Sexes: the cow is smaller, with thinner, shorter tusks and a more
  angular forehead: form `female`.
- Old: a bull's tusks grow all its life, long and heavy; the ears get
  torn, the temples sunken: form `old`.
- Season: no seasonal change: no coat.
- Morphs: all grey; no coat.
- Place: the skin takes the colour of the local soil (red, ochre) from
  dust bathing; that is a condition, not made for now.
- Juvenile at full size: no difference: no coat.
- Young: a calf is met in every herd, with a big head, short trunk, no
  visible tusks and a hairier skin: form `young`.
