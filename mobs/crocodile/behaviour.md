# Crocodile: behaviour

## Summary

- A long, low, armoured hunter that lies still for a long time and then strikes very fast.
- Animations: walk, run, swim, breathe, attack, hiss, eat_ground, death_roll, bask and sleep.
- The form `old` is darker and scarred, with a head 2 texels broader.
- It reads from far by the flat wedge head with visible teeth, the rows of back scutes and the long deep tail.
- The tail has three linked parts, so it bends like a wave when walking and swimming.
- Walk: the high walk with the belly off the ground, four slow beats, about 0.8 blocks per second.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The model stands in the high walk pose. Standing still it only
  breathes (`breathe`, one slow breath in 3 s); it neither sways its head
  nor flicks anything. Basking (`bask`) lowers it: belly on the ground,
  legs spread to the sides, the mouth slowly opening and held open.
- Both jaws are separate from each other: `jaw` is the lower one. Gaping
  also lifts the head, because the lower jaw lies near the ground.
- The teeth are flat planes on the jaws and show when the mouth is shut.
- Swimming, the legs lie back against the body. Only the tail pushes; the
  body sways a little against it.
- Swimming speed: the tail makes thrust like a fin, so nothing pushes back
  past the body. One full sweep takes 0.8 s, chosen by eye at the plan's
  6.2 blocks per second (#253): it carries the crocodile 1.4 of its
  3.62-block length. The 0.41 s that 0.7 lengths would take looked frantic.
- The attack starts with a short pull back, then head and body shoot
  forward and the jaws snap shut. The game moves the mob.
- Blinking is a texture swap (`crocodile_blink`).
- The belly slide and the gallop are left out; `run` is a short dash in the high walk.
- It takes food at the ground with its front lowered, then swallows with the
  head tossed back, as it cannot chew.
- The death roll is two turns about its length; the game draws the prey's carcass
  in its jaws.
- It sleeps flat on the bank as it basks, but with the jaws nearly shut and
  the head low, nothing moving but the breath, so the two read apart.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | four legs; `body` roll and slight sideways turn; `head` against it; `tail`, `tail_mid`, `tail_tip` swing late |
| `run` | chasing or fleeing on land | four legs, diagonal pairs; `head` steady; tail parts whip late |
| `swim` | in water | `tail`, `tail_mid`, `tail_tip` sweep as a wave (claimed: the tail drives it); `body` sways; legs back against the body; `head` steady |
| `breathe` | always (ambient) | `body` widens 0 to 2 %, one breath in 3 s |
| `attack` | prey or a player in reach | `body` back, then forward; `head` up; `jaw` wide, then shut (the hit at 0.58 s); hind legs push; tail parts whip late |
| `hiss` | a player comes close | `head` raised; `jaw` wide and trembling, the head swinging (the loop section); `body` up on its front legs; `tail_tip` flicks |
| `eat_ground` | food on the ground | `body` lowers its front; `head` and `jaw` shut on the food at the ground, then toss back (two bites and tosses are the loop section; the last toss swallows on the way out); feet planted |
| `death_roll` | holding prey in water | `body` spins twice from rest back to rest; legs back; tail parts trail |
| `bask` | resting in the sun | `body` sinks onto the belly; legs spread; `head` and `jaw` gape slowly and hold it open with slow breaths (the loop section); tail parts drift; then shut and up |
| `sleep` | tired | `body` sinks; legs spread; jaws nearly shut, only the breath (the loop section); `head` and `jaw` yawn, `head` looks round; `body` rises |

## Gait

- Walking speed: a lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying is a short dash with diagonal legs together
  (duty factor 0.3, a short moment with all feet off the ground); with a
  25 degree swing it covers 1.33 blocks a stride, so the clip travels the
  plan's 3.4 blocks/s at 2.6 strides a second (#253).
- Speeds and duty factors are estimated from general knowledge.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.68 |
| `front_leg_left` | 0.25 | 0.68 |
| `hind_leg_right` | 0.50 | 0.68 |
| `front_leg_right` | 0.75 | 0.68 |

With the step: the body rolls and turns a little from side to side once
per cycle, the head stays level and the tail follows as a late wave.
