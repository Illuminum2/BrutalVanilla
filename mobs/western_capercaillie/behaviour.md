# Capercaillie: behaviour

## Summary

- A turkey-sized forest grouse that struts on the forest floor, head bobbing once per step, stops to peck pine shoots, and bursts into a short whirring flight when startled.
- Animations: walk, breathe, graze (pecking), display (the cock's fan), take_off, fly, land and sleep (roosting).
- Reads from far by the heavy chest, the small head on a thick neck, the hooked pale beak, the green breast shield, the fan tail upright behind the cock and his red brow.
- Tail and folded wings follow the body late and small; the red brow is texture.
- Walk: a slow two-legged strut, the legs half a cycle apart, about 0.2-0.5 m/s while feeding.

## Behaviour

What the idea leaves open, and what the real bird does:

- On the ground the folded wings only follow the body; it gets going with a burst of short, heavy, whirring wingbeats, low and quick, usually up to a low branch a few blocks away.
- The head is held still while the body moves: it pushes forward as a foot plants and back as the other pushes off, once per step.
- Standing: the rest pose with a quick breath on top; the bird holds its head still, so there is no sway, and the game turns the head to look.
- Graze: pecks pine shoots and berries on the ground, the body tipped forward, lifting the head between pecks.
- Display, cocks only and on the ground: neck stretched up, beak at the sky, tail fanned vertically like a wheel, wings drooping and dragging, a slow turn; shorter to look around.
- The fan is the same tail part, turned up; no separate fan part.
- The hen (form `female`): about three quarters of the cock's length and half his weight, brown with black and silver barring, buffish below, an orange-buff breast, a short rounded rufous tail; a small red spot above the eye and the white spot on the wing bow, as the cock (Wikipedia, Western capercaillie). She has the cock's animations; in `display` her tail rises but hardly spreads, since each plate turns on by its own rest yaw (3 and 9 degrees on her).
- Blinking is a texture swap (`western_capercaillie_blink`).
- Sleep: capercaillie spend the night in old trees with horizontal branches (Wikipedia, Western capercaillie; the posture from memory), sitting on the belly with the legs drawn in, feathers fluffed and the head drawn into the shoulders.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` bob; `head` bob once per step and a slow swing; `tail` and folded wings follow |
| `breathe` | always, quiet while a gait or an action claims the body | `body` width, one breath a second |
| `graze` | feeding | `body` tips forward over the legs; `neck` slides out of the chest and reaches down, `head` counters it, and both look up between pecks (the loop) |
| `display` | a cock alone on the ground, before a hen | `tail` fans up; `wing_right`, `wing_left` drop; `neck` stretched up, `head` with the beak at the sky; a slow turn (the loop) |
| `take_off` | startled, or flying up to a branch | crouch, legs push off; `wing_right`, `wing_left` whirr; ends in `fly` |
| `fly` | in the air | `wing_right`, `wing_left` whirring; `neck` stretched forward, `head` level; `tail` in line; legs tucked |
| `land` | coming down from `fly` | `body` tips up; wings brake; legs swing forward; `tail` spreads and turns down; a dip on touchdown |
| `sleep` | at night | `body` down onto the belly, legs drawn in; `neck` and `head` drawn in; `tail` lowered; slow breathing (the loop); gets up and shakes its feathers |

## Gait

- A two-legged walk: the legs alternate half a cycle apart (the bird's own strut). Hurrying, the same walk plays faster; the real bird runs a few steps with quick flaps, then flies rather than runs.
- Speeds: a real capercaillie walks about 0.2-0.5 m/s while feeding, and flies in short bursts of 10-20 m/s (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.6 |
| `leg_right` | 0.50 | 0.6 |

With the step the body dips onto each planted foot, the head bobs forward as a foot plants and back as it pushes off, and the tail and folded wings follow late and small. The legs swing 28 degrees each way, a 0.32 block stride in 0.73 s, the plan's 0.43 blocks/s (#253).
