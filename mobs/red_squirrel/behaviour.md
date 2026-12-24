# Red squirrel: behaviour

## Summary

- A small, quick tree squirrel that hops about the forest floor, sits up to look around and nibbles food held in its front paws.
- First version: walk, idle, eat, run, bury and climb; the idea's four plus burying food and climbing.
- Update 1: sleep; then the animations in layers: the idle became the ambient `breathe`, the
  action `alert` and the gestures `ear_flick` and `tail_swish`; the old variants became the
  coats `dark` and `winter`.
- Reads from far by the big bushy tail standing up behind in an S, the tufted ears and the upright sitting pose.
- The tail flicks in waves and lags the body in every hop; the ears twitch.
- Walk: slow half-bound hops (both hind feet together, the front feet just apart); the run is a long full bound.

## Behaviour

What the idea leaves open, or the real animal does differently:

- On the ground a red squirrel almost never walks leg by leg; even
  foraging it moves in short hops, pausing between them. The game's
  walk is these hops.
- Sitting up: the body pitches up onto the hind legs, the front paws
  are held against the chest, the tail stands up against the back.
- The alarm flick is the tail jerked up and out in quick waves; the
  game plays it as the gesture `tail_swish`, on top of what the
  squirrel is doing. Sitting up to watch, ending in a stamp of a front
  foot, is the action `alert`; the game turns the head to look.
- Standing it holds still and moves in jerks: a fast breath, an ear
  twitching now and then, the tail flicking; no slow sway of the head.
- Eating: sits up, turns the food in both paws and strips it with
  short quick bites (fast small head nods). The paws are empty in the
  model; the game may draw a held item there later.
- Ear tufts are long only in the winter coat; the main model keeps
  short ones painted on the ear's tip, as they make the animal readable
  at this size. The winter coat adds the long tufts as parts of its own.
- Burying: scrapes a shallow hole with quick alternating front paws,
  pushes the food in with the snout, then pats the soil down.
- Sleeping: curled up in a low ball on its belly, the nose tucked down
  to the paws, the tail over back, ears and head like a blanket; on
  waking it stretches long before it moves off.
- Climbing: the game moves it along the trunk, up and head first down,
  and turns the whole animal to the bark; the animation is flat as a gait
  of the ground, legs spread and gripping in short bursts, tail straight
  out behind. Between six and seven quick strides a second (duty 0.4, the old footfall
  order); a gripping paw slides 3.4 texels back along the body, so it
  holds still on the bark at 3.5 blocks per second, the plan's climb (#253). The game plays the climb by time, so
  the paws match the bark only at that speed.
  Now and then it scampers along the underside of a branch the same way, upside down.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` arcs and pitches with each hop; `head` steadies; `tail`, `tail_mid`, `tail_tip`, ears follow late |
| `run` | fleeing a player | full bound on the legs; `body` stretches and bunches; `tail` streams out behind |
| `climb` | on a tree trunk | `body` low and level; legs spread, gripping in bursts; `tail` straight out behind |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 0.8 s |
| `eat_held` | foraging | `body` sits up; front legs at the mouth, turning; `head` quick bites (the loop); down again |
| `bury` | burying food | `body` pitched forward; front legs scrape in turn, `head` pushes the food in, the paws pat it down (the loop); `tail` up |
| `alert` | a noise, a threat nearby | `body` sits up on the hind legs and holds still (the loop); down again; `front_leg_right` stamps |
| `sleep` | night, resting | legs draw together; `body` sinks onto its belly; `head` tucks to the paws, ears laid back; the tail folds over back and head; asleep, slow breathing, `tail_tip` twitches (the loop); unfolds, looks round, stands up, stretches front low, a shake and a tail flick |
| `ear_flick` | at random (gesture) | one ear twitches back and out |
| `tail_swish` | at random (gesture) | `tail`, `tail_mid`, `tail_tip` jerk up in quick waves, the alarm flick |

## Gait

- Walking speed: a half-bound, short hops with a pause feel; the hind
  feet land together, ahead of where the front feet were. Running: a
  full bound with a flight phase. Speeds are general knowledge, not
  measured: hopping about 1 m/s, the dash up to about 5 m/s. The game
  sets its own speeds. The dash: each foot down 25 % of the cycle, a
  bound of 0.87 blocks in 0.2 s, 5 bounds a second at the plan's 4.3
  blocks/s (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `front_leg_left` | 0.00 | 0.45 |
| `front_leg_right` | 0.08 | 0.45 |
| `hind_leg_left` | 0.55 | 0.40 |
| `hind_leg_right` | 0.55 | 0.40 |

The duty factors are a guess for slow hops (below 0.5: a hop has a
moment with few feet down). With the step: the back arches as the hind
feet come forward and stretches as the front feet reach, the head stays
nearly level, the tail rolls through the hop half a beat late.
