# Golden eagle: behaviour

## Summary

- A big dark raptor that sits upright on high rock, watches with sharp head turns and spends most of its time soaring on still, broad wings.
- First version: walk, idle, preen, fly (soaring with a few slow, deep beats), stoop (a dive with the wings half folded), take-off and mantle (wings spread over prey).
- Reads from far by the upright perch, the golden nape, the heavy hooked beak, feathered legs and the spread finger feathers at the wing tips.
- Head moves in quick snaps and holds; the body stays still under it. Tail fans and tilts to steer in flight.
- Walk: a slow rolling stride on alternating feet, body swaying side to side; when hurrying, two-footed hops with a half-opened wing flap.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- On the ground a golden eagle walks with alternating steps, rocking from
  foot to foot; it hops only to cover ground quickly, helped by a wing
  beat. So `walk` is the stride and the hop is its fast form.
- Idle: breathing, sharp head turns with holds, a head tilt, a slow
  blink (a texture swap, `golden_eagle_blink`). Preening is a second idle:
  the beak runs through the chest and one wing, then a whole-body rouse
  (feathers puffed, a shake).
- Soaring is the main flight: wings fully spread with a slight upward
  bend, wing tips flexing, the tail fanned, the body banking into turns.
  Flapping is slow and deep, a few beats then a glide.
- Mantle: the real eagle spreads its wings low like a tent over its prey
  to hide it, hunched, looking round. It holds the pose, then folds back.
- Stoop: wings half folded at the wrist, tucked to the body, legs pulled
  back, head forward; it opens the wings and swings the feet forward at
  the end.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` sway and bob; `head` steadies; `tail` follows; wings half open when hopping |
| `idle` | standing | `body` breathing; `head` snaps, holds and tilts |
| `preen` | standing, at random | `head` to chest and `wing_left`; `wing_left` lifts a little; `body` rouse shake; `tail` shake |
| `fly` | in the air | `wing_right`, `wing_left` and `wing_tip_right`, `wing_tip_left` beat and glide; `tail` fans and tilts; `body` banks; legs tucked back |
| `stoop` | diving at prey | wings fold at `wing_tip_right`, `wing_tip_left`; `body` pitches down; legs back, then forward at the end |
| `take_off` | leaving the ground | `body` crouches and leans forward; legs push off; wings rise high and beat down hard twice; `tail` fans |
| `mantle` | standing over prey or a kill | wings spread wide and lowered to the ground, `wing_tip_right`, `wing_tip_left` drooping; `body` hunches forward; `tail` fanned down; `head` low, looking round |

## Gait

- Walking speed: alternating steps, a slow walk. Hurrying: two-footed
  hops with a wing flap, both feet together. Real speeds on the ground
  are not documented; soaring is about 45-52 km/h and a stoop can pass
  240 km/h (Wikipedia). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.65 |
| `leg_right` | 0.50 | 0.65 |

With the step: the body rolls over the planted foot and dips a little at
each footfall, the head holds still against the body's sway (unsure how
strongly on the ground; it is strong in perching birds), and the tail
swings late and small.
