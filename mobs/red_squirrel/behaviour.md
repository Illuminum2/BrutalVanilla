# Red squirrel: behaviour

## Summary

- A small, quick tree squirrel that hops about the forest floor, sits up to look around and nibbles food held in its front paws.
- First version: walk, idle, eat, run, bury and climb; the idea's four plus burying food and climbing.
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
- The alarm flick is the tail jerked up and out in quick waves, often
  with a stamp of a front foot; it belongs to the idle (a look-around
  that ends in a flick), not a pose of its own.
- Eating: sits up, turns the food in both paws and strips it with
  short quick bites (fast small head nods). The paws are empty in the
  model; the game may draw a held item there later.
- Ear tufts are long only in the winter coat; the main model keeps
  them, as they make the animal readable at this size.
- Burying: scrapes a shallow hole with quick alternating front paws,
  pushes the food in with the snout, then pats the soil down.
- Sleeping: curled up in a low ball on its belly, the nose tucked down
  to the paws, the tail over back, ears and head like a blanket; on
  waking it stretches long before it moves off.
- Climbing: the game moves it up the trunk; the animation turns it head
  up, body flat to the bark, legs spread and gripping in short bursts,
  tail hanging down as a counterweight.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` arcs and pitches with each hop; `head` steadies; `tail`, `tail_mid`, `tail_tip`, ears follow late |
| `idle` | standing | `body` sits up and down; `head` looks around; ear twitches; `tail`, `tail_mid`, `tail_tip` flick; `front_leg_right` stamps |
| `eat_held` | foraging | `body` sitting; front legs at the mouth, turning; `head` quick bites; `tail` still |
| `run` | fleeing a player | full bound on the legs; `body` stretches and bunches; `tail` streams out behind |
| `bury` | burying food | front legs scrape in turn; `head` down, pushes and nods; `body` pitched forward; `tail` up |
| `climb` | on a tree trunk | `body` pitched head up; legs spread, gripping in bursts; `head` looks round; `tail` hangs down |
| `fall_asleep` | settling to sleep | legs draw together; `body` sinks onto its belly; `head` tucks to the paws, ears laid back; `tail`, `tail_mid`, `tail_tip` fold over back and head |
| `sleep` | asleep | `body` breathes; `tail` and `head` rise and sink with it; `tail_tip` twitches |
| `wake_up` | waking | `tail` unfolds; `head` looks round; `body` stands, then stretches front low with the front legs forward; a shake and a tail flick |

## Gait

- Walking speed: a half-bound, short hops with a pause feel; the hind
  feet land together, ahead of where the front feet were. Running: a
  full bound with a flight phase. Speeds are general knowledge, not
  measured: hopping about 1 m/s, the dash up to about 5 m/s. The game
  sets its own speeds.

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
