# Golden eagle: behaviour

## Summary

- A big dark raptor that sits upright on high rock, watches with sharp head turns and spends most of its time soaring on still, broad wings.
- Flies by soaring (`glide`) and flapping (`fly`), takes off, stoops and lands; on the ground it walks, preens, mantles over prey and tears at it, and sleeps perched.
- Reads from far by the upright perch, the golden nape, the heavy hooked beak, feathered legs and the spread finger feathers at the wing tips.
- Head moves in quick snaps and holds; the body stays still under it. Tail fans and tilts to steer in flight.
- Walk: a slow rolling stride on alternating feet, body swaying side to side; when hurrying, two-footed hops with a half-opened wing flap.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- On the ground a golden eagle walks with alternating steps, rocking from
  foot to foot; it hops only to cover ground quickly, helped by a wing
  beat. So `walk` is the stride and the hop is its fast form.
- Standing: the rest pose with `breathe` on top, and a slow blink (a
  texture swap, `golden_eagle_blink`). The sharp head turns with holds are
  the game's look, not a clip. Preening is an action of its own: the beak
  runs through the chest and one wing, then a whole-body rouse (feathers
  puffed, a shake).
- Soaring is the main flight: wings fully spread with a slight upward
  bend, wing tips flexing, the tail fanned, the body banking into turns.
  Flapping is slow and deep, a few beats then a glide.
- Mantle: the real eagle spreads its wings low like a tent over its prey
  to hide it, hunched, looking round (the game turns the head). It holds
  the pose, then folds back.
- Stoop: wings half folded at the wrist, tucked to the body, legs pulled
  back, head forward; it opens the wings and swings the feet forward at
  the end.

- Flapping is laboured: 6-8 deep beats between glides of 2-3 seconds
  (Wikipedia), so the game changes between `fly` and `glide`. The real
  beat is faster (about 3 a second, estimated from its size); slowed here
  to read as heavy.
- The hop is `run` in the vocabulary, optional for birds. It is planned,
  not made: the eagle hops only short distances and flies when hurried.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` sway and bob; `head` steadies; `tail` follows; wings half open when hopping |
| `breathe` | always, on top of standing | `body` widens, one breath in 1.2 s; `head` and `tail` keep their size |
| `preen` | standing, at random | `head` to chest, to `wing_left` and back to chest (the loop section); `wing_left` lifts a little; `body` rouse shake; `tail` shake |
| `glide` | in the air, soaring | `wing_right`, `wing_left` and `wing_tip_right`, `wing_tip_left` beat and glide; `tail` fans and tilts; `body` banks; legs tucked back |
| `fly` | in the air, gaining height or hurrying | wings beat deeply, 0.6 s a beat; `wing_tip_right`, `wing_tip_left` fold on the upstroke; `body` and legs rise and sink, `head` stays level |
| `land` | coming down onto the ground or a perch | `body` rears up, legs swing forward, two braking strokes; the feet stand from 1.0 s on, the wings fold |
| `stoop` | diving at prey | wings fold at `wing_tip_right`, `wing_tip_left`; `body` pitches down; legs back, then forward; back into the glide |
| `take_off` | leaving the ground | `body` crouches and leans forward; legs push off; wings rise high and beat down hard twice; `tail` fans |
| `mantle` | standing over prey or a kill | wings raised, then spread wide and lowered to the ground, `wing_tip_right`, `wing_tip_left` drooping, held (the loop section); `body` hunches forward; `tail` fanned down; `head` low |
| `eat_ground` | eating prey on the ground | `body` tips forward over the feet, `head` bites, tugs and pulls (the loop section, two bites) and swallows; the feet hold the prey |
| `sleep` | at rest, perched | `body` shifts and settles on the legs, feathers puff, `head` sinks into the shoulders; asleep: `body` breathes, `head` rides on it (the loop section); waking: `head` up and round, stands up, `wing_left` and `leg_left` stretch back, then both wings arch; rousing shake |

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
