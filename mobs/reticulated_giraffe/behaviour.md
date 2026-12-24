# Reticulated giraffe: behaviour

## Summary

- A tall, calm browser that stands among acacias, pulling leaves from the treetops and chewing the cud for long stretches.
- Animations: walk, run and sleep from the idea and the rig; browse and drink to eat; standing is the ambients `breathe` and `sway` with the gestures `ear_flick` and `tail_swish`.
- It reads from far by the very long neck, the sloping back from high shoulders to low rump, the ossicones and the sharp-edged liver-red patches on white lines.
- To drink it splays its forelegs wide and lowers the whole neck to the water, then swings it up again fast.
- Walk: a slow lateral walk, the two legs of one side swinging almost together, about 1 block per second; above about 2.5 blocks per second a long-striding gallop.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the male: bald, thick-tipped ossicones and a bony bump
  on the forehead. The neck is split at its middle (`neck`, `neck_upper`)
  so it can curve, not only swing as one stick.
- Eating: giraffes browse; they almost never eat from the ground, so the
  idea's `eat_ground` becomes `browse` (neck and head up into a tree,
  tugging leaves; the jaw chews in the loop). Lowering the head to the
  ground is drinking, a new motion `drink`.
- Drink: forelegs step out wide (`front_leg_*` roll outward, `front_shin_*`
  keep the hooves flat), the neck lowers in one long arc, a few sips, then
  the head swings up quickly (a real giraffe is vulnerable there).
- Sleep: it folds the forelegs under, then the hind legs, and rests with the
  neck upright; in the loop it now and then curls the neck back and lays
  the head on its rump for a short deep sleep. It gets up rump first.
- Ears and the long tufted tail follow the body late; the tail swishes flies.
- Blinking is a texture swap (`reticulated_giraffe_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs and shins, same-side pairs nearly together; `body` rolls to the stepping side; `neck` and `neck_upper` pump forward and back with each front step; `tail` late |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | always (ambient) | `neck_upper` and `head` drift and nod; ears late |
| `ear_flick` | now and then (gesture) | one ear flicks |
| `tail_swish` | now and then (gesture) | `tail` swings to the side, tuft late |
| `run` | fleeing | four legs at a gallop, shins fold high; `neck` pumps strongly forward and back with the stride; `tail` curled up |
| `browse` | eating | `neck` and `neck_upper` stretch up and forward, `head` tilts up; tugs, then `jaw` chews (the loop) |
| `drink` | at water; at a low shrub with no leaves overhead near | front legs splay, `neck` and `neck_upper` lower in an arc, `head` dips (the loop); fast rise |
| `sleep` | going to sleep, asleep, waking | forelegs and shins fold, then hind; `body` down; `neck` upright; neck curls back, `head` on the rump (the loop); rump up first, stretch |

## Gait

- Walk: a lateral-sequence walk with a short lag between the hind and front
  leg of one side, so it looks like a pace; up to about 2 blocks per second.
- Run: a gallop from about 2.5 blocks per second, top speed far higher;
  giraffes have no trot. Each foot is down about 0.3 of the cycle; I am
  unsure of the exact footfall order and will take it from footage.
- The gallop's timing: a stride of 6.2 blocks in 0.7 s, about 1.4 strides a
  second at the plan's 8.8 blocks/s (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.12 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.62 | 0.70 |

With the step: the neck swings forward as each front foot leaves the ground
and back as it lands, the body rolls a little, the tail swings late.

## Forms and coats

- Sexes: the female has thinner ossicones with hair tufts on top and no
  forehead bump: form `female`.
- Old: old bulls darken almost to black-brown and their ossicones are bald
  and knobbly: form `old` (the idea's).
- Season, place and morph: the reticulated pattern does not change with
  season or place in a way seen at a few blocks; no coat.
- Young: a calf is common and has a short neck, short legs, tufted
  ossicones and lighter patches: form `young`.
- Masai, northern and southern giraffes are species of their own, so ideas
  of their own, not coats.
