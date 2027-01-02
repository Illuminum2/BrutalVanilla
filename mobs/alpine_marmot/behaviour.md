# Marmot: behaviour

## Summary

- A plump, short-legged ground squirrel that grazes on all fours and sits bolt upright to keep watch.
- Animations: walk and run, breathing, grazing, sleep, the lookout and the alarm whistle, and a flick of the tail.
- Reads from far by the round pear-shaped body, the small flat head with a blunt muzzle and the short bushy tail.
- On lookout it rears up on its hind legs, forepaws held against the chest; the whistle is one sharp jerk of the head, on watch or on all fours.
- Walk: a short lateral four-beat walk, body low; it bounds when it runs for its burrow.

## Behaviour

What the idea leaves open:

- Standing is the rest pose with fast breathing, about one breath a
  second; a small animal holds still, so there is no sway. Looking round
  is the game's.
- Grazing is head-down nibbling with quick chewing, then the head comes
  up again.
- Lookout: it sits back on its haunches and straightens to full height,
  forepaws hanging or held at the chest, the tail resting on the ground
  behind as a prop. Only the head turns, in short jerks.
- Whistle: the real call is a sharp single whistle with a jerk of the
  head. The clip is that jerk alone, so the game can play it over the
  standing watch or over standing on all fours; rising and dropping are
  the lookout's. The flee to the burrow is the run.
- Sleep: curled up, flat on the belly with the legs under it, the head
  tucked round to the flank and the tail wrapped to the same side;
  slow breathing, one breath in 2 s (general knowledge, not measured).
  Waking, it lifts the head, gets up and shakes itself.
- The tail flicks now and then, to one side and back.
- "Fat and slow in autumn" is a game speed, not an animation.
- The ears are tiny and barely move; they are parts only to stand
  tilted, and no animation moves them.
- Blinking is a texture swap (`alpine_marmot_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and sway; `head` nod; `tail` follows |
| `run` | fleeing to the burrow | four legs in a half-bound; `body` rocks and rises; `head` low and level; `tail` bobs |
| `breathe` | always, while the body is free | `body` widens and narrows |
| `graze` | feeding | `head` and `nape` down, muzzle in the grass, chewing nods |
| `sleep` | night, resting | `body` down on the belly, legs under it; `head` tucked to the flank; `tail` wrapped round |
| `lookout` | alert, no threat yet | `body` pitches up on the hind legs; front legs fold to the chest; `head` turns in jerks; `tail` flat on the ground |
| `whistle` | sees a threat | `head` jerks up once |
| `tail_swish` | now and then | `tail` flicks to one side and back |

## Gait

- Walking speed: lateral-sequence walk, short quick steps, the belly
  close to the ground. Running: a half-bound (both hind feet land
  together, the fore feet one after the other), about 3 to 4 m/s when
  fleeing (general knowledge, not measured). The game sets its speeds.
  The run's table: both hind feet at 0.00, the left fore foot at 0.45,
  the right at 0.55, each down 18 % of the cycle; a bound of 1.18
  blocks in 0.35 s, about 3 bounds a second at the plan's 3.4 blocks/s
  (#253).

The walk:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the round body sways side to side more than it bobs, the
head nods a little after each front foot and the tail trails low,
swinging late.
