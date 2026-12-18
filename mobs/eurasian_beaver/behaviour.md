# Beaver: behaviour

## Summary

- A round, low, brown beaver that waddles on land, sits up to gnaw wood and is at home in the water.
- Animations: walk, run, breathe, sway, eat_held, fell, swim, tail_slap, sleep, and the gestures sniff and ear_flick.
- Reads from far by the broad flat dark tail, the round hunched back and the light front teeth.
- The tail trails behind the body, late and small, and only moves strongly to swim, prop the sitting body or slap.
- Walk: a slow waddle in four beats, with short steps (10 degrees of leg swing) and a clear side-to-side roll, about 0.6 blocks per second.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Sitting, it rests on the hind feet with the tail flat on the ground
  behind it, and holds a twig in both front paws at the mouth. The wood is
  not part of the model.
- Gnawing is quick, small head nods in bursts with pauses; no jaw part.
- Swimming, only the hind feet paddle, in turn; the front paws are tucked
  against the chest. The tail steers.
- The slap is a surface alarm: the tail rises, strikes flat, and the body
  tips nose-down into the dive. The game moves the mob under water.
- Ears are small: one rare flick, no more. Blinking is a texture swap
  (`eurasian_beaver_blink`).
- Standing, it breathes and lets the head drift a little; now and then it
  lifts its nose to sniff. Looking round and turning the ears are the game's.
- Hurrying to the water it breaks into a short, clumsy gallop.
- It sleeps curled up on its belly; it wakes slowly, stretches low in front and shakes.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | four legs; `body` roll and bob; `head` nod; `tail` follows late, swaying |
| `breathe` | always, on top (ambient) | `body` widens and narrows, one breath in 2 s |
| `sway` | always, on top (ambient) | `head` drifts 4 degrees to each side and nods 1.5 |
| `run` | fleeing to the water | four legs gallop; `body` bobs; `head` nods; `tail` bounces late |
| `eat_held` | eating, undisturbed | `body` sits up about the hind hips; hind legs planted; front legs to the mouth; `head` nods in bursts (the loop: three bursts); `tail` flat on the ground |
| `fell` | at a tree trunk | `body` stands up about the hind hips; hind legs planted; front legs to the trunk; `head` tilts to one side, then the other, and nods in bursts (the loop: both sides); `tail` props |
| `swim` | in water | hind legs paddle in turn; front legs tucked; `body` sways; `head` up and level; `tail` waves slowly |
| `tail_slap` | threat near, at the surface | `tail` up, then down hard; `body` tips nose-down; `head` follows; hind legs kick |
| `sleep` | tired | way in: `body` sinks, legs tuck under, `head` and `tail` turn in; asleep (the loop): `body` breathes, `ear_right` twitches; way out: `head` and `tail` uncurl, `head` looks round, `body` rises (the hurry stretch), stretches; `head`, ears and `tail` shake |
| `sniff` | gesture, every 6 to 20 s | `head` lifts 6 degrees and nods twice |
| `ear_flick` | gesture, every 10 to 30 s | one ear flicks back 18 degrees and out 8 |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: a gallop, hind feet, then front feet.
- Speeds are general knowledge and estimated, not measured.
- Swimming: the game swims it at the plan's 1.7 blocks/s. Each hind foot
  sweeps 44 degrees either way, 2.5 strokes a second, in turn, and pushes
  back past the body as fast as the game moves it (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the body rolls once per cycle over the planted legs (the
waddle), the head nods after each front footfall, and the tail swings
sideways once per cycle, late.

## Contributor decisions

- Teeth: kept light brown. Concern: the idea asks for orange teeth. A new
  orange ramp was offered; the contributor approved the texture without it.
