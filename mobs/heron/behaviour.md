# Grey heron: behaviour

## Summary

- A tall, thin wader that stands still in shallow water for long stretches, then spears a fish with one lightning strike of its S-shaped neck.
- First version: walk, idle (still, a slow neck shift, the plume stirs), strike (a slow lean, the flash strike, a head toss to swallow), fly and take-off.
- Reads from far by the long legs, the folded S neck, the dagger beak and the black plume at the back of the head.
- In flight the neck folds back onto the shoulders and the legs trail straight behind, with slow, deep wingbeats.
- Walk: a slow two-beat walk with high-lifted feet and a head bob (the head waits, then shoots forward), played faster when wading quickly.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The strike has a lead-in, as in the real bird: the neck stretches
  forward and the body leans in slowly, a pause, then the strike down
  and forward in two or three ticks. After it, a head toss swallows the
  fish; the fish itself is not part of the model.
- The neck is two parts (`neck`, `neck_upper`) so the S can unfold in
  the strike and fold tight in flight; the head and beak are one part.
- The plume is a flat plane in the middle of the back of the head, a
  base and a drooping tip (`plume`, `plume_tip`); it only follows the
  head, late and small, the tip later still.
- The wings unfold to a real heron's span: spread they are stretched
  along the span by 1.3, as the golden eagle's (a folded wing is shorter),
  and the torso, which slopes down to the back at rest, turns level
  (note 10).
- Legs turn at the hip only in the walk (the gait tool), so the "high
  step" is a larger lift and a slow swing. The lower shank and toes are a
  part of their own (`foot_right`, `foot_left`), straight at rest and in
  the walk: it folds when a leg is tucked up.
- Standing: the rest pose with `breathe` on top, the body one breath in
  1.2 s. A bird holds its head still, so there is no `sway`; looking
  along the water is the game turning the head; blinking is a texture
  swap (`heron_blink`). The heron makes no gestures.
- It sleeps as real herons rest: on one leg, the other folded up to the
  belly, the neck sunk into the shoulders. Waking, the neck comes up and
  it looks round, the folded leg comes down, then it stretches one wing
  and the leg of that side back together and shakes. The game shows the
  blink texture while it sleeps.
- Food on the ground is a fish picked up without haste, turned head first
  with two tosses and swallowed whole; herons do not tear food apart.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | `leg_right`, `leg_left`; `body` bob; `neck`, `neck_upper`, `head` bob; `plume`, `tail` follow |
| `breathe` | always (quiet while a gait or `sleep`, `take_off`, `land` holds the body) | `body` widens; `neck`, legs and `tail` keep their size and place |
| `strike` | standing in water, at random, or attacking a fish | `body` leans; `neck`, `neck_upper` stretch, then the wait (the loop); they shoot down; `head` tosses; `plume` follows |
| `fly` | in the air | `wing_right`, `wing_left` (with `wing_tip_right`, `wing_tip_left`) beat; `torso` level; `neck`, `neck_upper` folded; legs trail back; `body` heaves with the beat |
| `take_off` | leaving the ground, then `fly` | `body` crouches and rises; wings unfold and raise, `torso` turns level, two downstrokes running into fly's beat; neck folds back; legs swing back |
| `land` | coming down from `fly` | fly's beat dies away; `body` tips up; spread wings brake with two strokes; legs swing forward, touch down ahead; the body comes over them, the wings fold |
| `eat_ground` | a fish on the ground | `body` and neck down to it, two nips; lifted; held a moment, two head tosses (the loop); the neck gulps |
| `sleep` | at rest at night | `body` over the left leg; `leg_right`, `foot_right` fold up; `neck`, `neck_upper` sink, `head` on the breast; asleep (the loop): `body` breathes and sways over the foot, `tail`, `foot_right` twitch once; waking: neck up, `head` looks round; the leg comes down (the hurry stretch); `wing_right` and `leg_right` stretch back; a shake from head to tail |
| `preen` | standing, at random | `neck`, `head` to the breast; the breast, the left wing, the breast and the right wing in turn (the loop), the wing combed held out a little; a shake |

## Gait

- Walking: a bipedal walk, left and right half a cycle apart, both feet
  down briefly at each step. Herons do not run; they take off instead.
- Speeds (general knowledge, not measured): stalking about 0.2 to 0.4
  blocks/s, a brisk wade up to about 1 block/s; flight about 10 blocks/s
  at about two wingbeats a second. The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.65 |
| `leg_right` | 0.50 | 0.65 |

With the step: the head holds still while the body walks under it, then
shoots forward (a head bob, as in most walking birds); the body rocks
slightly over the planted foot; plume and tail follow late and small.

## Contributor decisions

- In flight the neck stays up in its S, as first approved. Concern: real
  herons fly with the neck pulled back onto the shoulders.
