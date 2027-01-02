# Alpine chamois: behaviour

## Summary

- A slim, long-legged mountain goat-antelope that stands alert on ledges and bounds away up rock at the first alarm.
- Animations: walk, run, graze and sleep from the idea and rig, leap between ledges, and an alarm `alert` with a forefoot stamp; standing is `breathe` and `sway` with `ear_flick`, `tail_swish` and the `whistle` gesture.
- It reads from far by the short black horns hooked backwards at the tip, the white face with a black stripe through each eye, and the thin dark legs.
- Alarmed, it freezes with the head high, stamps a forefoot, gives a sharp whistle and flees uphill.
- Walk: a light four-beat walk, about 1 block per second; above about 3 blocks per second it gallops in long bounds.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Both sexes have horns; the male's are a little thicker and more sharply hooked. The main model is an adult in the summer coat (pale yellow-brown, dark dorsal stripe).
- "Idle" is the ambients `breathe` and `sway` plus the gestures `ear_flick`, `tail_swish` and `whistle`, not a clip of its own.
- The idea's `eat_ground` is for meat-eaters; a chamois grazes grass and herbs, so it gets `graze` (browsing shrubs is planned).
- Alarm (`alert`): head and neck up, ears forward, one forefoot stamps once, then back to rest. The whistle is the separate gesture so the game can play it on top of `alert` or `run`.
- Leap: crouch, push off with the hind legs, front legs tucked, land on the front feet. The clip lifts the body itself; the game must not add that height again.
- Sleep: kneels on the forelegs, then lowers the rump; legs folded under, head up or chin on the ground (see `lying` reference).
- Ears and tail follow the body late and a little; horns never bend.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `run` | fleeing | four legs at a gallop; `body` pitches; `neck` and `head` level; ears back, `tail` up |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | always (ambient) | `head` drifts and nods, ears late |
| `ear_flick` | now and then (gesture) | one ear flicks back |
| `tail_swish` | now and then (gesture) | `tail` flicks to the side |
| `whistle` | alarmed (gesture) | `head` jerks up, `neck` stiffens |
| `alert` | a noise or a player near | `neck`, `head` up; ears forward; `front_leg_right` stamps once |
| `leap` | jumping between ledges | `body` tips up, then down; front legs tuck; hind legs push, then stretch back; ears and `tail` late |
| `graze` | eating plants | `body`, `neck`, `head` down, feet planted; `head` tugs once (the loop); up again |
| `sleep` | going to sleep, asleep, waking | forelegs fold, then hind legs; `body` down; `neck`, `head` last; one slow breath (the loop); rump up first, then the front |

## Gait

- Walk: lateral sequence (hind foot, then the front foot of the same side), up to about 2 blocks per second.
- Run: a rotary gallop with long bounds above about 3 blocks per second; hind feet 0.00 and 0.08, front feet 0.45 and 0.55, each down 0.24 of the cycle, swing 42; 2.9 blocks per 0.36 s (near 8.2 blocks per second, the plan speed; re-timed in #253, strides lengthened 2026-12). The neck turns against the body's rocking, so the head stays level; knees and hocks bend only while the foot is in the air. Real top speed is about 50 km/h; speeds and duty factors are estimates.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.62 |
| `front_leg_left` | 0.25 | 0.62 |
| `hind_leg_right` | 0.50 | 0.62 |
| `front_leg_right` | 0.75 | 0.62 |

With the step: the head nods a little after each front footfall, the body rolls slightly, ears and tail swing late.

## Forms and coats

- Sexes: alike in colour; horns differ only a little in thickness and hook. Not made.
- Age: the kid has horn buds, a shorter muzzle, a fuzzy paler coat and longer legs for its size. Made: `young`.
- Old animals: no visible change beyond slightly longer horns. Not made.
- Season: the winter coat is dark brown-black with a long dorsal mane and the face looks paler by contrast. Made: `winter`.
- Regional colour (Tatra, Balkan subspecies) is too subtle to show. The Pyrenean chamois is a species of its own: a mob idea, not a coat.
