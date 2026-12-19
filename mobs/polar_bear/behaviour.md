# Polar bear: behaviour

## Summary

- A big white bear of the ice that pads along head-low on a long neck, scenting the wind, and leaves a player alone unless its cub is near.
- Standing is its rest pose with `breathe` and `sway`; `sniff` (the head up, working the air) is its gesture, its keenest sense.
- Built on our brown bear's layout, about 15% larger; reads apart from it by the white coat, no shoulder hump, the head carried low on a short neck, and the longer muzzle.
- Swims with the forepaws only, the hind legs trailing; shakes the water off when it climbs out.
- Walk: a slow lateral four-beat walk, about 1.5 m/s, small leg swing (about 14 degrees); run: a short heavy gallop.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Swimming: a polar bear paddles with the big forepaws alone; the hind
  legs trail together and steer. Only the head and a strip of the back
  show. So `swim` is not in walk order like the brown bear's paddle.
- Climbing out of water it shakes from the head back to the rump
  (`shake`); the game plays it on leaving water.
- At the top of the rear the head lifts and sniffs; the game's
  look-around turns the head.
- The attack (a cub near): up on the hind legs, then down hard with both
  forepaws, the vanilla polar bear's move; the head bites forward.
- The idea's wait at the water's edge is still-hunting, ending in a
  strike with both forepaws: planned as `lurk` and `pounce`.
- Eating at a kill: forepaws hold it down, the head tears with backward
  jerks and chews (head nods, no jaw part).
- Sleep: lies on its belly, the muzzle laid on the forepaws (in the cold
  it covers the nose with a paw, not made).
- The ears are small and round and barely move; no `ear_flick`. The tail
  is a short stub that only follows the body.
- The forefeet turn a little inwards (pigeon-toed): for the model.
- Blinking is a texture swap (`polar_bear_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and a slight roll; `head` low, nods and swings; `tail`, ears follow |
| `run` | chasing or fleeing | four legs; `body` heave; `head` low and stretched; `tail` follows |
| `breathe` | always (ambient) | `body` widens |
| `sway` | standing (ambient) | `head` drifts low side to side on the long neck |
| `sniff` | at random (gesture) | `head` lifts high, the nose works the air in small nods |
| `swim` | in deep water (a gait played by time) | `front_leg_right`, `front_leg_left` paddle in turn; hind legs trail together; `body` low and level; `head` up |
| `shake` | leaving water | `body` twists side to side from the front back; `head` leads; legs planted; `tail` follows |
| `rear` | to look, or a player close | `body` pitches up about the hind hips to upright; hind legs planted; front legs hang; `head` sniffs at the top |
| `attack` | a player near its cub | up on the hind legs, down hard with both forepaws; `head` bites forward |
| `eat_ground` | at food on the ground | front low, forepaws forward; `head` down, tearing and chewing |
| `sleep` | resting | lies on the belly, muzzle on the forepaws (all legs, `body`, `head`); breathes slowly; gets up front first, stretches, shakes |

## Gait

- Walking speed: lateral-sequence walk, hind foot then the fore foot of
  the same side, about 5.5 km/h (1.5 m/s) for long distances
  (Wikipedia). Running: a gallop of up to about 40 km/h in short bursts;
  it overheats fast, so runs are short. The switch is above about
  2.5 m/s, a guess. Footfall order from general knowledge of bears, not
  timed from footage. The gallop is a 0.36 s stride of 2.6 blocks (swing
  30), so it matches the plan's 7.3 blocks per second at about 2.8 strides
  a second (#253).
- Swimming: about 2 to 3 m/s; the forepaws stroke in turn, 32 degrees
  either way, 0.57 s a full cycle (both strokes), played by time. At the
  plan's 2.6 blocks/s the stroking forepaws push back past the body as
  fast as the game moves it (#253).

| leg | walk touch-down (0-1) | walk duty | run touch-down | run duty |
|---|---|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 | 0.00 | 0.28 |
| `front_leg_left` | 0.25 | 0.65 | 0.45 | 0.28 |
| `hind_leg_right` | 0.50 | 0.65 | 0.10 | 0.28 |
| `front_leg_right` | 0.75 | 0.65 | 0.55 | 0.28 |

With the step: the body dips onto each front foot and rolls a little
toward the planted side (the rolling gait), the low head nods after
each front footfall and swings once per cycle, the tail follows late.

## Forms and coats

- Sexes: males are up to twice the females' weight, with longer hair on
  the forelegs; at a few blocks it is size. Not made: the game scales.
- Old: a scarred muzzle and a yellowed coat (the idea). Made: `old`.
- Season: the coat moults in summer and looks creamy yellow from sun and
  seal oil, whitest after the autumn moult. Not made: the contributor chose the forms only.
- Morphs: none; all are white.
- Place: no regular difference in colour. Not made.
- Juvenile coat: none; a subadult looks like a small adult.
- Young: the cub, met with its mother. Made: `young` (the idea).
