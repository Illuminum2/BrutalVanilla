# Marmot: behaviour

## Summary

- A plump, short-legged ground squirrel that grazes on all fours and sits bolt upright to keep watch.
- First version: walk, idle, lookout and whistle; all four from the idea.
- Reads from far by the round pear-shaped body, the small flat head with a blunt muzzle and the short bushy tail.
- In lookout and whistle it rears up on its hind legs, forepaws held against the chest; the whistle is a sharp nod with a tail flick.
- Walk: a short lateral four-beat walk, body low; it bounds when it runs for its burrow.

## Behaviour

What the idea leaves open:

- Grazing is head-down nibbling with quick chewing, then the head comes
  up to look round; that is the idle.
- Lookout: it sits back on its haunches and straightens to full height,
  forepaws hanging or held at the chest, the tail resting on the ground
  behind as a prop. Only the head turns, in short jerks.
- Whistle: the real call is a sharp single whistle with a jerk of the
  head and body and a flick of the tail; then it drops to all fours.
  The flee to the burrow is the game moving it at running speed.
- "Fat and slow in autumn" is a game speed, not an animation.
- The ears are tiny and barely move; they are not parts of their own.
- Blinking is a texture swap (`marmot_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and sway; `head` nod; `tail` follows |
| `idle` | standing | `head` down nibbling and up looking; `body` breathing; `tail` sways |
| `lookout` | alert, no threat yet | `body` pitches up on the hind legs; front legs fold to the chest; `head` turns in jerks; `tail` flat on the ground |
| `whistle` | sees a threat | from upright: `head` and `body` jerk forward once; `tail` flicks up; then back down |

## Gait

- Walking speed: lateral-sequence walk, short quick steps, the belly
  close to the ground. Running: a half-bound (both hind feet land
  together, the fore feet one after the other), about 3 to 4 m/s when
  fleeing (general knowledge, not measured). The game sets its speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the round body sways side to side more than it bobs, the
head nods a little after each front foot and the tail trails low,
swinging late.
