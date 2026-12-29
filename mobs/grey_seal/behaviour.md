# Grey seal: behaviour

## Summary

- A heavy, torpedo-shaped seal of rocky coasts that hauls out to rest on rocks and beaches and swims fast and curious near boats.
- On land it does not walk but galumphs: the body humps like a caterpillar, the fore flippers pull, the hind flippers stay off the ground.
- In water the hind flippers sweep side to side and drive it; the fore flippers lie against the body.
- Its own motion is the banana pose on a rock (`bask`): on its side, head and hind flippers raised for hours.
- Walk: a slow galumph, the seal hitching forward in heaves, about 0.5 blocks per second; run: longer heaves, about 1.3; swim about 2.

## Behaviour

What the idea leaves open, or the real animal does differently:

- A seal's hind flippers point backwards and cannot turn forward under
  the body, so it never stands on four limbs. It lies on its belly at
  rest; the rig's leg parts are its flippers.
- The body bends at the lower back (`hips`, a part of its own), so the
  galumph's hump and the swimming sweep come from the body itself. The
  thick neck is a part of its own (`neck`) so the head can rise high.
- The idea's "idle" is `breathe` and `sway` with the gesture `flipper_scratch`:
  seals scratch face and belly with the claws of a fore flipper often.
- Seals swallow small fish whole and shake and tear bigger ones; on land
  `eat_ground` is a grab, a shake of the head and a toss to swallow.
- It sleeps lying on its belly or side, head down, eyes shut; waking it
  yawns and stretches.
  The eyes shut by the blink texture: `[play]` marks `eyes_shut` (2.0 s)
  and `eyes_open` (8.8 s) in `sleep` tell the game when to hold
  `grey_seal_blink` (note 7).
- Blinking is a texture swap (`grey_seal_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | `hips` arch while planted, `body` lunges nose up; `front_leg_right`, `front_leg_left` lift and reach in the lunge; `neck` holds the head level; `hind_leg_right`, `hind_leg_left` held up |
| `run` | fleeing on land | the same, with longer heaves and a higher lunge |
| `swim` | in water | `hips`, `hind_leg_right`, `hind_leg_left` sweep side to side (claimed); `body` sways a little against them; fore flippers against the body; `neck`, `head` steady |
| `breathe` | always (ambient) | `body` swells and settles, irregularly as seals breathe |
| `sway` | standing still (ambient) | `neck`, `head` drift and nod |
| `flipper_scratch` | at random (gesture) | one fore flipper forward to the throat and chest, three strokes, back; `head` tilts towards it |
| `eat_ground` | food on the ground | `neck`, `head`, `jaw` grab, shake, toss and swallow (the loop section) |
| `bask` | resting on a rock | `body` rolls onto its side; `neck`, `head` and the hind flippers rise into the banana pose (the loop: slow breaths); back down |
| `sleep` | tired | `body` settles flat; `neck`, `head` down; only slow breathing (the loop); a yawn (`jaw`), a stretch, up |

## Gait

- On land at every speed: the galumph, the seal hitching forward in
  heaves. Planted, the belly and both fore flippers lie still while the
  hips are drawn up and the loin arches over the hind flippers' root;
  then the chest is thrown up and forward (nose up), the back flattens,
  and the fore flippers lift, reach forward and settle again. The run is
  the same with fewer, longer heaves than a frantic walk would have:
  a longer stride, a higher lift. Both gaits plant the fore flippers
  together.
- The body moves as one: the loin never slides into the chest, and the
  arch stays at 2 texels so the joint does not open (note 5). The arch
  and the chest's rise are one wave running forward along the back,
  overlapping (note 6), packed into the heave: after each touchdown the
  seal lies still for a moment, 0.25 of the walk's cycle and 0.1 of the
  run's (note 9).
- Speeds are estimates: galumphing about 0.5 m/s, dashes faster. As
  built: walk 6.5 texels a cycle of 0.8 s (0.51 blocks per second, 1.25
  heaves a second), run 11 texels in 0.53 s (1.3, 1.9 heaves), the
  plan's run speed (#253).
- Swimming: the sweep makes thrust like a fin, so no flipper pushes back
  past the body. As a first estimate (#253), one full sweep carries the
  seal 0.7 of its 2.91-block length: 0.47 s a sweep at the plan's 4.3
  blocks per second, 2.1 sweeps a second.
- The gait tool assumes legs standing on the ground, so the walk is
  keyed from poses, solved so the planted parts move back exactly with
  the ground; `measure` reads it back.

| part on the ground | touch-down (0-1) | duty factor (walk / run) |
|---|---|---|
| `front_leg_left`, `front_leg_right` | 0.00 | 0.60 / 0.50 |
| `body` (chest belly) and `hips` (pelvis belly) | 0.00 | 0.60 / 0.50 |
| `hind_leg_left`, `hind_leg_right` | held up, riding on the planted pelvis | 0.60 / 0.50 |

With the heave: the chest rises 1.5 (walk) or 2.5 (run) texels and 7 or
10 degrees nose up; the neck turns against it, so the head stays nearly
level and nods 3 or 4 degrees; the hind flippers are held up 12 or 15
degrees.

## Forms and coats

- Sexes: clearly different. Bulls are larger, dark with pale blotches,
  with a long convex "Roman" nose and a thick scarred neck; cows are
  paler silver-grey with dark blotches and a flatter, slimmer head. The
  main model is the bull; the form `female` is made. She is 2.4 blocks long
  (0.83 of the bull), 10 texels high against 12, with a slimmer neck and a
  4-wide muzzle level with the forehead.
- Old animals: bulls get more scars; no change a player would see at a
  few blocks beyond the bull's. Not made.
- Season: the yearly moult fades the coat browner for some weeks; small.
  Not made.
- Colour morphs: individuals range from near-black to pale, without
  distinct morphs. Not made.
- Place: Baltic and Atlantic grey seals look alike. Not made.
- Juvenile at full size: none.
- Young: the white, woolly pup on the beach for its first three weeks,
  round, with large dark eyes. The form `young` is made. It is 1.4 blocks
  long (about half the bull), with a large head on almost no neck.
- A mob of its own: the harbour seal (*Phoca vitulina*), smaller with a
  short, dog-like face, could be a later idea.
