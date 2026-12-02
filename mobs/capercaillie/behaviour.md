# Capercaillie: behaviour

## Summary

- A turkey-sized forest grouse that struts on the forest floor, head bobbing once per step, stops to peck pine shoots, and bursts into a short whirring flight when startled.
- First version: walk, idle (pecking), display (the cock's fan) and fly, in that order.
- Reads from far by the heavy chest, the small head on a thick neck, the fan tail upright behind the cock and his red brow.
- Tail and folded wings follow the body late and small; the red brow and the beard under the chin are texture.
- Walk: a slow two-legged strut, the legs half a cycle apart, about 0.2-0.5 m/s while feeding.

## Behaviour

What the idea leaves open, and what the real bird does:

- On the ground the folded wings only follow the body; it gets going with a burst of short, heavy, whirring wingbeats, low and quick, usually up to a low branch a few blocks away.
- The head is held still while the body moves: it pushes forward as a foot plants and back as the other pushes off, once per step.
- Idle: pecks pine shoots and berries on the ground, lifting the head and looking around between pecks.
- Display, cocks only and on the ground: neck stretched up, beak at the sky and open, tail fanned vertically like a wheel, wings drooping and dragging, a slow turn; shorter to look around.
- The fan is the same tail part, turned up; no separate fan part.
- Blinking is a texture swap (`capercaillie_blink`).
- Not in the first version: eating, and flying up to roost on a branch at night.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` bob; `head` bob once per step and a slow swing; `tail` and folded wings follow |
| `idle` | standing | `body` breathing; `head` down to peck and up; `head` turn; `tail` small sway |
| `display` | a cock alone on the ground, before a hen | `tail` fans up; `wing_right`, `wing_left` drop; `body`, `head` and neck up; a slow turn |
| `fly` | startled, or flying up to a branch | `wing_right`, `wing_left` whirring; `body` pitched; `tail` flares; legs tucked |

## Gait

- A two-legged walk: the legs alternate half a cycle apart (the bird's own strut). Hurrying, the same walk plays faster; the real bird runs a few steps with quick flaps, then flies rather than runs.
- Speeds: a real capercaillie walks about 0.2-0.5 m/s while feeding, and flies in short bursts of 10-20 m/s (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.6 |
| `leg_right` | 0.50 | 0.6 |

With the step the body dips onto each planted foot, the head bobs forward as a foot plants and back as it pushes off, and the tail and folded wings follow late and small.
