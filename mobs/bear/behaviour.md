# Bear: behaviour

## Summary

- A heavy, slow brown bear that ambles head-low, stops to sniff, and warns before it attacks.
- First version: walk, idle, rear (the warning) and attack (a front-paw swipe); eat, sniff and sleep come later.
- Reads from far by the shoulder hump above the rump, the low head with a short snout and thick straight legs.
- Ears, tail and the neck ruff only follow the body, late and small.
- Walk: a slow lateral four-beat walk, about 15 degrees of leg swing, the same walk played faster when hurrying.

## Behaviour

What the idea leaves open:

- The rear's "look around" is the same animation without the hold; no
  separate animation.
- The chewing in `eat` is head nods; no jaw part.
- No tail wag and no ear motion in the walk beyond a passive follow: the
  real animal barely moves either.
- Blinking is a texture swap (`bear_blink`).
- Later, not in the first version: `eat` (head down, chewing nods),
  `sniff` (head raised, scenting), `sleep` (on the belly, head on the
  front paws).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod and slow swing; `ear_left`, `ear_right`, `tail`, `ruff` follow |
| `idle` | standing | `body` breathing; `head` turn; one ear flick |
| `rear` | player close (warning); shorter to look around | `body` pitches up about the hind hips; hind legs stay planted; front legs hang; `head` up; `ruff` follows |
| `attack` | player stays | `front_leg_right` swipes out and down; `body` and `head` lean into it |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: the same walk faster; real bears amble, pace
  or gallop there, left out for now.
- Speeds: a real brown bear walks about 1 to 1.5 m/s (general knowledge,
  not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the body dips onto each front foot (the gait tool's bob),
the head nods after each front footfall and swings once per cycle, and
the tail and ears follow late and small.
