# Grey seal: behaviour

## Summary

- A heavy, torpedo-shaped seal of rocky coasts that hauls out to rest on rocks and beaches and swims fast and curious near boats.
- On land it does not walk but galumphs: the body humps like a caterpillar, the fore flippers pull, the hind flippers stay off the ground.
- In water the hind flippers sweep side to side and drive it; the fore flippers lie against the body.
- Its own motion is the banana pose on a rock (`bask`): on its side, head and hind flippers raised for hours.
- Walk: a slow galumph, about 0.5 blocks per second; run: a faster galumph with bigger humps, about 1.5; swim about 2.

## Behaviour

What the idea leaves open, or the real animal does differently:

- A seal's hind flippers point backwards and cannot turn forward under
  the body, so it never stands on four limbs. It lies on its belly at
  rest; the rig's leg parts are its flippers.
- The body bends at the lower back (`hips`, a part of its own), so the
  galumph's hump and the swimming sweep come from the body itself. The
  thick neck is a part of its own (`neck`) so the head can rise high.
- The idea's "idle" is `breathe` and `sway` with the gesture `scratch`:
  seals scratch face and belly with the claws of a fore flipper often.
- Seals swallow small fish whole and shake and tear bigger ones; on land
  `eat_ground` is a grab, a shake of the head and a toss to swallow.
- It sleeps lying on its belly or side, head down, eyes shut; waking it
  yawns and stretches.
- Blinking is a texture swap (`grey_seal_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | `body` and `hips` hump in turn; `front_leg_right`, `front_leg_left` plant and pull; `neck`, `head` bob against the hump; `hind_leg_right`, `hind_leg_left` and `tail` held up, trailing |
| `run` | fleeing on land | the same, with bigger humps and longer reaches, the flippers together |
| `swim` | in water | `hips`, `hind_leg_right`, `hind_leg_left` sweep side to side (claimed); `body` sways a little against them; fore flippers against the body; `neck`, `head` steady |
| `breathe` | always (ambient) | `body` swells and settles, irregularly as seals breathe |
| `sway` | standing still (ambient) | `neck`, `head` drift and nod; the hind flippers curl and spread slowly |
| `scratch` | at random (gesture) | one fore flipper to the face or belly and back; `head` tilts towards it |
| `eat_ground` | food on the ground | `neck`, `head`, `jaw` grab, shake, toss and swallow (the loop section) |
| `bask` | resting on a rock | `body` rolls onto its side; `neck`, `head` and the hind flippers rise into the banana pose (the loop: slow breaths); back down |
| `sleep` | tired | `body` settles flat; `neck`, `head` down; only slow breathing (the loop); a yawn (`jaw`), a stretch, up |

## Gait

- On land at every speed: the galumph, an inchworm motion along the body.
  At the start of a cycle both fore flippers plant and hold the chest up
  while the hips are drawn forward (the back arches); then the hips take
  the weight and the chest is pushed forward and down onto the belly
  while the flippers reach forward. The run is the same with a longer
  reach and a higher arch. Whether grey seals plant the fore flippers
  together or a little apart varies; together is chosen for the run, a
  small offset for the walk.
- Speeds are estimates: galumphing about 0.5 m/s, short dashes up to
  about 1.5 m/s; cruising in water 1 to 2 m/s, bursts faster.
- The gait tool assumes legs standing on the ground, so the walk is
  keyed by hand and its contacts checked with `gait.contacts`.

| part on the ground | touch-down (0-1) | duty factor |
|---|---|---|
| `front_leg_left` | 0.00 | 0.55 |
| `front_leg_right` | 0.05 | 0.55 |
| `hips` (belly under the pelvis) | 0.45 | 0.65 |
| `body` (chest) | 0.55 | 0.50 |
| `hind_leg_left`, `hind_leg_right` | never | 0 |

With the step: the head bobs against the chest (up while the chest is
held up), the hind flippers lift and trail as the hips arch.

## Forms and coats

- Sexes: clearly different. Bulls are larger, dark with pale blotches,
  with a long convex "Roman" nose and a thick scarred neck; cows are
  paler silver-grey with dark blotches and a flatter, slimmer head. The
  main model is the bull; the form `female` is made.
- Old animals: bulls get more scars; no change a player would see at a
  few blocks beyond the bull's. Not made.
- Season: the yearly moult fades the coat browner for some weeks; small.
  Not made.
- Colour morphs: individuals range from near-black to pale, without
  distinct morphs. Not made.
- Place: Baltic and Atlantic grey seals look alike. Not made.
- Juvenile at full size: none.
- Young: the white, woolly pup on the beach for its first three weeks,
  round, with large dark eyes. The form `young` is made.
- A mob of its own: the harbour seal (*Phoca vitulina*), smaller with a
  short, dog-like face, could be a later idea.
