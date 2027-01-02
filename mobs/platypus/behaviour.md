# Platypus: behaviour

## Summary

- A flat, low, dark brown platypus with a broad grey bill and a paddle tail, at home in quiet water and clumsy on land.
- Animations: swim, walk, run, breathe, graze (the bill swept over the bottom), float, dig and sleep.
- Reads from far by the flat bill and the flat tail at either end of a low body, the legs sprawled out to the sides.
- Swimming, only the front feet row, in turn; the hind feet and tail trail and steer.
- Walk: a slow sprawled four-beat walk with the body swinging side to side, about 0.3 blocks per second; a fast trot to the water.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Under water the eyes and ear openings close (a groove on each side
  of the head); it finds food with the bill. No ear parts: it has no
  outer ears.
- Dives are short, about 35 s, with about 13 s at the surface between
  them (Wikipedia). The food goes into cheek pouches and is chewed at
  the surface, lying flat: that is `float`.
- On land the front webbing is folded back under the feet; it walks on
  the knuckles of the front feet with the legs sprawled out, so the body
  swings from side to side and stays close to the ground.
- It digs its burrow into an earth bank with the front claws, the hind
  feet braced.
- It sleeps curled in the burrow, the tail folded under or over the body.
- No `sway`: a small animal holds still and moves in jerks (the
  ambients' small row).
- Shy: near a player it runs to the water and dives. The game moves it;
  the dive is the `swim`.
- Males carry a small spur on each hind ankle, under a texel at this
  size: not modelled. Blinking is a texture swap (`platypus_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `swim` | in water | front legs row in turn; hind legs trail, splayed; `body` sways a little; `tail` waves slowly and steers; `head` level |
| `walk` | moving on land | four sprawled legs; `body` yaws and rolls over the planted legs; `head` swings against the body; `tail` follows late |
| `run` | fleeing to the water | four legs in a quick sprawled trot; `body` swings faster; `tail` bounces |
| `breathe` | always, on top (ambient) | `body` widens and narrows |
| `graze` | under water, foraging on the bottom | `head` low, sweeping side to side (the loop); `body` tips nose-down; front legs paddle slowly |
| `float` | at the surface after a dive | `body` flat, legs spread out; `head` nods while chewing (the loop); `tail` flat |
| `dig` | at an earth bank | front legs scrape in turn; hind legs braced; `head` down; `body` tips nose-down and rocks |
| `sleep` | tired, in a burrow | way in: legs tuck, `body` curls, `tail` folds under; asleep: slow breathing (the loop); way out: uncurls and stretches |

## Gait

- Walking: a sprawled walk in four beats, as in the study below,
  about 0.3 blocks per second; hurrying, a running trot on the
  diagonals up to about 1 block per second. From memory of Fish et al.
  (2001, platypus on a treadmill, about 0.2 to 1.1 m/s): walk at low
  speeds, running trot when fast. The order of the footfalls is
  estimated, not measured.
- The running trot: diagonal pairs, each down 45 % of the cycle; a
  stride of 0.42 blocks in 0.44 s, about 2.3 strides a second at the
  plan's 0.95 blocks/s (#253).
- Swimming: alternate strokes of the front feet, about 0.4 blocks per
  second cruising (estimated). The game swims it at the plan's 0.86
  blocks/s: each front foot sweeps 45 degrees either way, two strokes a
  second, and pushes back past the body as fast as the game moves it
  (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.25 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.75 | 0.70 |

With the step: the body bends and swings side to side (yaw) once per
cycle, as in a lizard, the head swings back against it to stay
pointed ahead, and the tail swings late.

## Forms and coats

- Sexes: males larger (about 50 against 43 cm) and spurred; size alone
  is not a form and the spur is under a texel: no `female`.
- Old: no visible sign of age: none.
- Season: no seasonal coat: none.
- Morphs: no colour morphs in the wild. The idea's rare `shiny` (the fur
  glowing blue-green as under ultraviolet light) was tried with a new
  ramp and removed again by the contributor: not made.
- Place: Tasmanian animals are larger, not differently coloured: none.
- Juvenile coat: none.
- Young: juveniles leave the burrow fully furred at about 80 % of
  adult length (Wikipedia): close to a small adult. Made as a real
  juvenile (the contributor's choice over the idea's puggle look): adult
  proportions, a slightly shorter bill and torso, softer fur.
