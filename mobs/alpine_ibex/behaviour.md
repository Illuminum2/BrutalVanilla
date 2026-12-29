# Ibex: behaviour

## Summary

- A sturdy mountain goat that stands on ledges for a long time, chewing, and hops between rocks in short, sure jumps.
- Animations: walk, leap and clash from the idea; run, graze and sleep from the rig; standing is the ambients `breathe` and `sway` with the gestures `ear_flick` and `tail_swish`.
- It reads from far by the two huge ridged horns that curve back, the thick neck and the plain brown coat.
- In the clash it rises on its hind legs, tilts its head and drops forward onto its horns.
- Walk: a calm four-beat walk, about 1 block per second; the same walk plays faster when it hurries.

## Behaviour

What the idea leaves open, or the real animal does differently:

- In the wild females with their kids and males are in herds of their own,
  about one in three of males (estimate).
- The main model is the male. Its horns are boxes in steps and reach back
  to about the middle of the body.
- Chewing: the lower jaw moves sideways in a small circle, so `jaw` is a
  part of its own. It chews with the head low in `graze` (its loop section).
- Leap: it crouches, pushes off stretched, gathers its legs at the top and
  lands on the front legs. The animation itself lifts the body 12 texels
  (0.75 block); the game must not add that height again.
- Clash: the real male rises, holds for a moment, turns its head a
  little to one side and strikes down. The horns meet below head height.
- The horns are bone, so they never bend. Beard, ears and tail follow the
  body late and a little.
- Grazing: all four feet stay put; body, neck and head share the bend.
- Sleep: it kneels on its forelegs first, then lowers the rump. The legs are
  folded under the body and the chin is down. It gets up rump first, then
  stretches its forelegs out and shakes.
- Fleeing uphill plays `run`; choosing the way uphill is the mod's AI. Blinking is a texture
  swap (`alpine_ibex_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `beard`, `tail` follow |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | always (ambient) | `head` drifts to each side and nods; `beard` late |
| `ear_flick` | now and then (gesture) | one ear flicks back and down |
| `tail_swish` | now and then (gesture) | `tail` flicks to the side |
| `leap` | jumping between ledges | `body` tips up, then down; front legs tuck; hind legs push, then stretch back; `neck` and `head` stay level; `beard`, `ear_left`, `ear_right` and `tail` late |
| `run` | fleeing | four legs at a gallop; `body` heaves and pitches; `neck` and `head` level; ears back, `tail` up; `beard` late |
| `graze` | eating plants | `body`, `neck` and `head` down, feet planted; `head` tugs, `jaw` chews, `neck` sweeps (the loop) |
| `sleep` | going to sleep, asleep, waking | forelegs fold, then hind legs; `body` down; `neck` and `head` last; `body` and `head` breathe and `ear_left` twitches (the loop); `head` up, `neck` looks round; hind legs, then forelegs (the hurry stretch); stretch; shake from `head` to `tail` |
| `clash` | two males meet | `body` rears about the hips; front legs fold; `neck` and `head` tilt, then strike down; `beard` and `ear_left`, `ear_right` late |

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), up to about 1.5 blocks per second.
- Run: a gallop, the two hind feet one after the other, then the two front
  feet; each foot is down for 0.28 of the cycle (hind 0.00 and 0.10, front
  0.45 and 0.55).
- Speeds and duty factors are estimates, not measurements.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.62 |
| `front_leg_left` | 0.25 | 0.62 |
| `hind_leg_right` | 0.50 | 0.62 |
| `front_leg_right` | 0.75 | 0.62 |

With the step: the head nods a little after each front footfall, the body
rolls slightly, and the tail and beard swing late.

Gallop (`run`), swing 30 degrees; the short duty gives a 2.1 block
stride, so the clip travels the plan's 7.6 blocks/s at 3.6 strides a
second (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.28 |
| `hind_leg_right` | 0.10 | 0.28 |
| `front_leg_left` | 0.45 | 0.28 |
| `front_leg_right` | 0.55 | 0.28 |
