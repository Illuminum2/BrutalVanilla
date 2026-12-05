# Moose: behaviour

## Summary

- A tall, calm loner that wades and browses, ignores a player far away, and charges one that comes too close.
- Animations: walk, trot, run, idle, graze (low, kneeling), graze_high, sleeping (fall_asleep, sleep, wake_up), shake, warn, charge, attack and thrust.
- It reads from far by the very long legs, shoulder hump, drooping nose, dewlap and broad antlers.
- The warning comes before every charge: ears back, head low, so the player can still back off.
- Walk: a slow four-beat walk with high steps, about 1 block per second; it trots to hurry and gallops to flee or chase.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the bull, as in the concept image.
- Feeding: the neck is short for such long legs. To reach low grass the
  real animal kneels on its front knees (`graze`); at tall grass and
  shrubs only the neck bends down (`graze_high`). The front legs have a
  knee for this (and for lying down); in the walk it folds a little while
  the foot is in the air.
- Warning: the ears lie flat, the head drops, the hump looks higher and
  one front hoof stamps.
- Charge and attack: a short rush, then a strike with a front hoof. This is
  how the real animal fights off wolves and people.
- Thrust: head low, then a push forward and up with the antlers. Real
  bulls do this in the autumn mating season, mostly against other bulls.
- The female has no antlers. Its model keeps `thrust`, because forms share
  all animations, but the game should not play it.
- Shake: after wading, it shakes its head; the ears and dewlap
  follow.
- The antlers are bone and never bend. Ears, dewlap and the short
  tail follow the body late and a little.
- Wading and ignoring players is the mod's AI, not an animation. Blinking
  is a texture swap (`moose_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs, lifted high; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `bell`, `tail` follow |
| `idle` | standing | `body` breathing; `muzzle` chews; `head` turns slowly; one ear turns; `tail` flicks |
| `shake` | standing, at random or after water | `head` twists quickly from side to side; `ear_left`, `ear_right`, `bell` late |
| `graze` | at low grass | `body` tips forward; `front_leg_left`, `front_leg_right` kneel, `front_shin_left`, `front_shin_right` fold back; `neck` and `head` down; `muzzle` pulls and chews; `bell` hangs |
| `graze_high` | at tall grass or shrubs | only `neck` and `head` down; `muzzle` chews |
| `warn` | player close | `ear_left`, `ear_right` back; `neck` and `head` low; `front_leg_right` stamps |
| `charge` | after the warning | `body` crouches, then rushes forward; all legs; `bell`, ears, `tail` late |
| `attack` | the hit itself | `body` rises on the hind legs; `front_leg_right` strikes down; `bell`, ears, `tail` late |
| `trot`, `run` | hurrying; fleeing or chasing | all legs, swung high; `neck` and `head` level or low; `bell`, ears, `tail` late |
| `fall_asleep`, `sleep`, `wake_up` | resting | front first, then the rump; legs folded under; `neck` and `head` sink; waking: rump up first, `neck` stretches, `head` shakes |
| `thrust` | a bull meets a rival | `neck` and `head` drop, then push forward and up; `body` leans in; hind legs push; `bell`, ears late |

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), up to about 1.5 blocks per second.
- The real animal trots when it hurries, from about 2 blocks per second:
  diagonal pairs (duty 0.42). It rarely gallops; `run` is that gallop
  (duty 0.32).
- Speeds and duty factors are estimates, not measurements.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.64 |
| `front_leg_left` | 0.25 | 0.64 |
| `hind_leg_right` | 0.50 | 0.64 |
| `front_leg_right` | 0.75 | 0.64 |

With the step: the head nods after each front footfall, the body rolls
slightly, and the dewlap and tail swing late.

The hind legs are plain columns, as the red deer's; the front legs have a
knee (`front_shin_right`, `front_shin_left`) for kneeling and lying, which
folds a little in the walk only while the foot is in the air (the owner's
review in pull request #38).

## Contributor decisions

- Add a knee joint to the legs; concern: the guide asks for one box per leg, and the walk tool cannot plan a knee, so it bends only in the air. Owner's pass (pull request #38): the hind legs plain columns; a knee on the front legs only, for the low graze and lying, folding a little in the walk.
- More details on the model (note 2): taken back on the body after the owner's review in pull request #38 (fewer boxes, detail painted); the antlers keep theirs. The knee stays, as two boxes of the same thickness.
