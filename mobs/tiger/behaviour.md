# Tiger: behaviour

## Summary

- The largest cat: a solitary ambush hunter that walks its range alone, stalks low through tall grass and rushes the last few metres.
- Signature tier: stalk, pounce and a paw-and-bite attack, a swim, eating lying down over the kill, a cat's sleep, a roar, and marking trees by rubbing and raking its claws; ears flick and the tail tip twitches.
- Reads from far by the orange coat with black stripes, the white cheeks and eye spots, the low-slung head and the long tail hanging in a curve.
- Walk: a lateral four-beat walk at about 1 block per second, head low, shoulder blades rolling; the run is a gallop in short rushes.

## Behaviour

What the idea leaves open:

- The head is carried low, at or below the shoulders; the shoulder blades
  rise and fall with each front step. The hind legs are a little longer,
  so the rump stands slightly higher than the withers.
- Stalk: belly near the ground, head forward and low, ears forward, slow
  placed steps that freeze mid-step; the tail lies low, only its tip moves.
- The rush is the `run`; the `pounce` is the short leap at its end, the
  forepaws reaching to grab while the hind feet stay near the ground (a
  tiger drags prey down rather than landing on top). The `attack` is a
  forepaw swipe followed by a bite.
- Eats lying on its belly, the forepaws holding the kill, the head tilted
  to shear with the side teeth.
- Swims with all four legs paddling, only the head and the top of the
  back above water; it often backs into water rump first.
- Marks trees by rubbing its cheek and neck on the bark (`rub`), by
  standing up and raking its claws down a trunk (`scratch`, a new name in
  the vocabulary), and by spraying (not animated).
- Roars seldom, to call over long distances; the friendly chuff is a
  sound only.
- Sleeps up to 18 hours a day, on its side or curled.
- Parts beyond the rig: `jaw` (bite, eating, roar, the yawn on waking) and the
  tail in three groups, `tail`, `tail_mid`, `tail_tip`, so the curve and
  the twitching tip can move apart.
- Climbing: cubs climb gladly; from about 16 months their weight makes it
  hard, and a grown one seldom goes up, at a run, when it is chased
  ([Lairweb](https://lairweb.org.nz/tiger/tree.html)). So a grown one only
  gets onto a log at most 4 blocks up, from something heavier, and a cub
  climbs on into the crown. Height and speeds are estimates.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` shoulder roll; `head` small nod; tail groups swing late |
| `run` | chasing, fleeing | four legs in a gallop; `body` flexes; `head` low and steady; tail out behind for balance |
| `stalk` | approaching prey | legs bent so the body sits low; slow steps with pauses; `head` low and forward; `tail_tip` twitches |
| `swim` | in water | four legs paddle; `body` low and level; `head` up; tail trails |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts and nods a little |
| `ear_flick` | at random (gesture) | one ear flicks back |
| `tail_swish` | at random (gesture) | `tail_mid` and `tail_tip` flick to one side |
| `pounce` | the end of a rush | crouch, the hind legs push, forelegs reach forward and down; `tail` swings for balance; ears back |
| `attack` | the hit | a forepaw swipes down, then `head` bites forward with `jaw` open; ears flat |
| `eat_ground` | eating a kill | lies down, forepaws forward; `head` tears and tilts, `jaw` works (the loop); gets up |
| `sleep` | resting | lies down and rolls onto its side; slow breathing, an ear or tail twitch (the loop); wakes, yawns with the `jaw`, stretches, gets up |
| `rub` | marking its range | leans in; `body` and `head` slide along the trunk and back (the loop), `head` tilted, ears back |
| `roar` | warning, calling | `head` forward and down, `jaw` wide; `body` heaves; ears back |
| `scratch` | marking its range | rises on the hind legs, forelegs high on the trunk; forelegs rake down in turns (the loop); `tail` sways for balance; drops back |
| `climb` | on a tree trunk | `body` low and level, turned to the bark by the game; one leg after the other, splayed round the trunk, reaches ahead and grips; `head` a little up; `tail` straight out behind |
| `scramble` | on a tree trunk, from danger | as `climb`, both forelegs and then both hind legs in bounds; `ear_*` back |

## Gait

- Walking speed: a lateral-sequence walk, like all cats, about 1 m/s
  (1 block per second; general knowledge, not measured). Tigers trot
  little; above the walk they gallop. `run` is a rotary gallop of short
  rushes, up to about 15 m/s for a few seconds (general knowledge; the
  footfall order is from cats in general, not checked on a tiger). The
  game sets its own speeds. The phases and duty factor below are an
  estimate for a slow cat walk, not measured on a tiger.
- The `run` gallop: hind feet down at 0.00 and 0.10, fore feet at 0.45
  (right) and 0.57 (left), each down 25 % of the cycle, swing 30; 2.384
  blocks per 0.28 s (8.5 blocks per second, the plan speed; re-timed in
  #253).
- Swimming: the four legs paddle as before, 0.63 s a cycle, played by
  time. At the plan's 1.7 blocks/s the paddling feet push back past the
  body as fast as the game moves it (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulders roll with each front foot, the head nods a
little and stays low, the tail swings slowly a beat behind the hips with
its tip curled up.

## Forms and coats

- Sexes: the male is up to half again heavier, with a broader head and a
  longer cheek ruff; otherwise alike. Size alone is the game's scaling, so
  no `female`.
- Age: an old tiger is bonier with loose skin and a sagging belly, a
  greyer, faded coat, worn teeth and a scarred face: the form `old`.
- Season: the coat changes with the season only in the Amur tiger, which
  the `snow` coat covers; no season coat.
- Morphs: the white tiger (`pale`, rare); a near-black pseudo-melanistic
  tiger lives wild in Similipal, India (`dark`): not made, the contributor chose `pale` and `snow`. The golden
  tabby is known only from zoos: not made.
- Place: the Amur tiger of snowy forests is paler, with a longer, thicker
  coat and fewer stripes: `snow`.
- Juvenile: a full-grown young tiger looks like an adult: none.
- Young: cubs have a big head, big paws, short legs and a fluffier coat:
  the form `young`.
