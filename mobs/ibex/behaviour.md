# Ibex: behaviour

## Summary

- A sturdy mountain goat that stands on ledges for a long time, chewing, and hops between rocks in short, sure jumps.
- Animations: walk, idle, leap and clash from the idea; run, graze and the three of sleep from the rig.
- It reads from far by the two huge ridged horns that curve back, the thick neck and the plain brown coat.
- In the clash it rises on its hind legs, tilts its head and drops forward onto its horns.
- Walk: a calm four-beat walk, about 1 block per second; the same walk plays faster when it hurries.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the male. Its horns are boxes in steps and reach back
  to about the middle of the body.
- Chewing: the lower jaw moves sideways in a small circle, in bursts with
  pauses, so `jaw` is a part of its own.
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
  swap (`ibex_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `beard`, `tail` follow |
| `idle` | standing | `body` breathing; `jaw` chews; `head` turns slowly; one ear flicks; `tail` flicks |
| `leap` | jumping between ledges | `body` tips up, then down; front legs tuck; hind legs push, then stretch back; `neck` and `head` stay level; `beard`, `ear_left`, `ear_right` and `tail` late |
| `run` | fleeing | four legs at a gallop; `body` heaves and pitches; `neck` and `head` level; ears back, `tail` up; `beard` late |
| `graze` | eating plants | `body`, `neck` and `head` down, feet planted; `jaw` chews; an ear and `tail` flick |
| `fall_asleep` | going to sleep | forelegs fold, then hind legs; `body` down; `neck` and `head` last |
| `sleep` | asleep | `body` and `head` breathe; `ear_left` twitches |
| `wake_up` | after sleep | `head` up, `neck` looks round; hind legs, then forelegs; stretch; shake from `head` to `tail` |
| `clash` | two males meet | `body` rears about the hips; front legs fold; `neck` and `head` tilt, then strike down; `beard` and `ear_left`, `ear_right` late |

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), up to about 1.5 blocks per second.
- Run: a gallop, the two hind feet one after the other, then the two front
  feet; each foot is down for 0.35 of the cycle (hind 0.00 and 0.10, front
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
