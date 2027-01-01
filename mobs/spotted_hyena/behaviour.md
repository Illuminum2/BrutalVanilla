# Spotted hyena: behaviour

## Summary

- A heavy-fronted, sloping-backed scavenger and hunter of the savanna that lives in clans, is out at night and steals kills.
- First version: walk, run (the gallop), eating a kill on the ground, sleep, the bite, and its own `whoop` call; standing is `breathe` and `sway` with an ear flick and a sniff.
- Reads from far by the back sloping down from high shoulders to a low rump, the big head on a thick neck, the round ears, dark spots on a sandy coat and the short tail with a black brush.
- Blinking is a texture swap; turning the head and ears to a sound is the game's.
- Walk: a lateral four-beat walk with the head carried low; running is a transverse gallop at the plan's 9 blocks/s, 40 degrees of leg swing.

## Behaviour

What the idea leaves open:

- The front legs are longer than the hind legs and the shoulders are
  massive, so the back slopes down to the rump in every pose; the head is
  carried at or below the shoulder line, lower when walking.
- The tail hangs down at rest and when walking; it is held up, its brush
  bristling, when excited or attacking, and tucked when it gives way.
- Whoop: the long-distance call. The hyena lowers its head almost to the
  ground, mouth a little open, and calls a series of whoops, each rising
  as the head lifts a little; then stands normally again. No jaw part:
  the open mouth is painted.
- The giggle is a sound only (frustration, being chased off a kill); it
  needs no animation of its own.
- Steal kills: the game moves it; the animation is `eat_ground`, tearing
  with the head and neck, braced on the forelegs.
- Sleeps by day lying flat on its side or belly, often in a den or in
  shallow water; not curled like a cat. The clip lies on the belly: on
  its side the one-box legs would stand out sideways in the air.
- Sexes look alike (the female is larger, which the game scales).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls a little; `head` low, nodding with the front steps; `ear_left`, `ear_right`, `tail` follow |
| `run` | chasing, fleeing | four legs in a transverse gallop; `body` rocks fore and aft; `head` low and forward; `tail` lifts |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts, nods and tilts a little |
| `ear_flick` | at random (gesture) | one ear flicks back |
| `sniff` | at random (gesture) | `head` lifts and works the air |
| `whoop` | at night, at random (action) | `head` lowers almost to the ground, then lifts a little with each whoop (the loop); `body` front dips; `tail` still |
| `eat_ground` | eating a kill | braced on the forelegs, `head` down tearing and tugging back (the loop) |
| `attack` | the hit | `head` lunges forward and bites; ears back; `tail` up |
| `sleep` | day, resting | lies down on its belly, forelegs folded forward, hind legs out behind, head low on the paws; slow breathing, an ear twitch (the loop); wakes, looks round, gets up front first, shakes |

## Gait

- Walking speed: lateral-sequence walk, about 1-1.5 m/s. Its usual way to
  travel is the lope, a slow rocking canter at about 10 km/h (2.8 m/s),
  kept up for hours; the full gallop reaches about 50-60 km/h in a chase
  (Wikipedia, general knowledge). `run` is that gallop, at the plan's
  9 blocks/s (#253); the lope and the trot are left out.
- Unsure: whether it paces (same-side pairs) at walking speed; footage
  will decide, the lateral walk is the default.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the heavy shoulders roll with each front foot, the head
nods a little with it, the tail swings slightly behind.

Gallop (`run`), a transverse gallop (no footage measured); the short duty
and a 40 degree swing give a 2.83 block stride, so the clip travels the
plan's 9 blocks/s at 3.2 strides a second; the body rocks once a stride
and the neck turns against it, so the head glides:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.24 |
| `hind_leg_right` | 0.10 | 0.24 |
| `front_leg_left` | 0.45 | 0.24 |
| `front_leg_right` | 0.55 | 0.24 |

## Forms and coats

- Sexes: alike at a few blocks (the female is larger and heavier); no form.
- Old: no clear sign beyond a worn, faded coat; no form.
- Season: no change of coat with the season; none.
- Morphs: the ground colour runs from sandy to greyer and the spots fade
  with age, but there are no clearly different colour types; none.
- Place: no distinct place coats; none.
- Young: yes. A cub is born near-black and plain, with a large head and
  short legs, and gets its spots at two to three months: `young`.
