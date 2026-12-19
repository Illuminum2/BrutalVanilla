# European herring gull: behaviour

## Summary

- A big white-and-grey coastal gull that stands in flocks facing the wind, glides along the shore, floats on the sea and comes to anyone who fishes.
- Stiff-winged glides and a slow, easy flapping flight; it takes off with a short run and a hop, into the wind.
- Its long call is the sign of the coast: the head dips, then is thrown up and back with the bill wide open.
- On water it sits high like a cork and paddles; it sleeps sitting down with the bill tucked into the back feathers.
- Walk: a bipedal walk with a slight roll over the planted foot and no head bob, about 0.5 to 1 block/s; it breaks into a short run only to take off.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- Gulls do not bob the head when they walk (unlike pigeons and herons); the body rolls a little from foot to foot instead.
- Standing is the rest pose with `breathe`; a bird holds its head still, so no `sway`. Facing the wind and looking round is the game turning the body and head.
- Snatching a scrap is `eat_ground`: a quick peck and grab, a tug, the head up to gulp it down. On wet sand it may first trample with the feet to bring worms up; that is left out.
- `call` is the long call: the head dips low, then is thrown up and back with the bill open in a run of loud cries, and comes back down. It stands or floats while calling.
- On water the body sits high and level, the wings folded, the tail up; the feet paddle in turn under it. This is `swim` (floating and paddling).
- Sleep: it sits down on the belly, turns the head back and tucks the bill into the back feathers.
- Parts beyond the rig: `tail`; the wing has a `wing_tip_*` part so the hand can fold and the wings can hold the stiff, slightly bent glide.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | `leg_right`, `leg_left`; `body` rolls; `tail` follows |
| `breathe` | always | `body` widens and narrows |
| `swim` | on water | `leg_right`, `leg_left` paddle; `body` bobs; `tail` |
| `take_off` | leaving ground or water, then `fly` | `body` crouches, a run of two steps and a hop; wings unfold, two strong downstrokes |
| `fly` | in the air | `wing_right`, `wing_left`, `wing_tip_*` beat; `body` heaves; legs tucked back |
| `glide` | in the air, at random or in wind | wings held out, tips swept back a little, small corrections; `tail` steers |
| `land` | coming down | wings brake, legs swing forward, touch down, wings fold |
| `eat_ground` | food or a scrap on the ground | `body`, `head` down; peck, tug (the loop); head up, gulp |
| `call` | standing or floating, at random | `head` dips, then is thrown up and back, `bill` opens; `body` arches; wings lift a little |
| `sleep` | at night | `body` sits down, legs fold; `head` turns back onto the back; slow breathing (the loop); stands up, stretches a wing, shakes |

## Gait

- Walking: bipedal, left and right half a cycle apart, both feet down briefly at each step. About 0.5 to 1 block/s; a short run (about 2 to 3 blocks/s) only to take off. Flight about 10 blocks/s at roughly three wingbeats a second (general knowledge, not measured).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.60 |
| `leg_right` | 0.50 | 0.60 |

With the step: the body rolls slightly over the planted foot, the head stays level and steady, the tail rocks late and small. The legs swing 32 degrees each way, a 0.38 block stride a little over twice a second, the plan's 0.86 blocks/s (#253).

Swimming: the feet paddle in turn, 28 degrees either way, a 0.405 block stroke in 0.47 s, about two strokes a second per foot; they push back past the body as fast as the game moves it, the plan's 0.86 blocks/s (#253). The wings stay folded.

## Forms and coats

- Sexes: alike in plumage; the male is only larger. No `female` form (size alone is not a form).
- Old: an old gull looks like any adult. Not made.
- Season: in winter the white head and neck get grey-brown streaks. The coat `winter`.
- Morphs in one place: none.
- Place: northern birds have a slightly darker grey back; too small to show at a few blocks. Not made.
- Juvenile: full-sized first-year birds are mottled brown with a dark bill and are common in every flock. The coat `juvenile`.
- Young: downy grey, dark-spotted chicks leave the nest within days and walk about the colony; a player on a cliff or beach could meet them. The form `young` is offered; the contributor decides.
