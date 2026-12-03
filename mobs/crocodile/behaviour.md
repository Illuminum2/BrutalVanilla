# Crocodile: behaviour

## Summary

- A long, low, armoured hunter that lies still for a long time and then strikes very fast.
- Animations: walk, run, idle, swim, attack, hiss, eat_ground, death_roll, fall_asleep, sleep and wake_up.
- The form `old` is darker and scarred, with a head 2 texels broader.
- It reads from far by the flat wedge head with visible teeth, the rows of back scutes and the long deep tail.
- The tail has three linked parts, so it bends like a wave when walking and swimming.
- Walk: the high walk with the belly off the ground, four slow beats, about 0.8 blocks per second.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The model stands in the high walk pose. Idle lowers it: belly on the
  ground, legs spread to the sides, mouth slowly opening and closing.
- Both jaws are separate from each other: `jaw` is the lower one. Gaping
  also lifts the head, because the lower jaw lies near the ground.
- The teeth are flat planes on the jaws and show when the mouth is shut.
- Swimming, the legs lie back against the body. Only the tail pushes; the
  body sways a little against it.
- The attack starts with a short pull back, then head and body shoot
  forward and the jaws snap shut. The game moves the mob.
- Blinking is a texture swap (`crocodile_blink`).
- The belly slide and the gallop are left out; `run` is a short dash in the high walk.
- It swallows with the head tossed back, as it cannot chew.
- The death roll is two turns about its length; the game draws the prey.
- It sleeps flat on the bank with the jaws gaping.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | four legs; `body` roll and slight sideways turn; `head` against it; `tail`, `tail_mid`, `tail_tip` swing late |
| `idle` | still, on land | `body` down on the belly, slow breathing; legs spread; `jaw` and `head` gape slowly; `tail_tip` shifts |
| `swim` | in water | `tail`, `tail_mid`, `tail_tip` sweep as a wave; `body` sways; legs back against the body; `head` steady |
| `attack` | prey or a player in reach | `body` back, then forward; `head` up; `jaw` wide, then shut; hind legs push; tail parts whip late |
| `hiss` | a player comes close | `head` raised; `jaw` wide and held; `body` swells; front legs push up; `tail_tip` flicks |
| `run` | chasing or fleeing on land | four legs, diagonal pairs; `head` steady; tail parts whip late |
| `eat_ground` | food on the ground | `head` and `jaw` bite, then toss back; feet planted |
| `death_roll` | holding prey in water | `body` spins twice; legs back; tail parts trail |
| `fall_asleep` | tired | `body` sinks; legs spread; `head` and `jaw` open a little |
| `sleep` | asleep | `head` and `jaw` breathe; `tail_tip` flicks |
| `wake_up` | waking | `head` and `jaw` yawn; `head` looks round; `body` rises |

## Gait

- Walking speed: a lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying is a short dash with diagonal legs together
  (duty factor 0.50).
- Speeds and duty factors are estimated from general knowledge.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.68 |
| `front_leg_left` | 0.25 | 0.68 |
| `hind_leg_right` | 0.50 | 0.68 |
| `front_leg_right` | 0.75 | 0.68 |

With the step: the body rolls and turns a little from side to side once
per cycle, the head stays level and the tail follows as a late wave.
