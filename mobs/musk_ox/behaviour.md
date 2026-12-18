# Musk ox: behaviour

## Summary

- A heavy, low grazer of the tundra in small herds, wrapped in a skirt of guard hair that nearly reaches the ground, the horns sweeping down and out from a broad boss.
- First version: walk, run, breathing and sway, graze, sleep, and the bull's threat: warn (rubs its face on a foreleg, paws) and attack (a head-low butt).
- Reads from far by the boxy hump-backed body on short pale legs, the hanging hair skirt and the bright horns on a low head.
- The hair skirt and throat hair follow the body late and small; the tail and ears are hidden in the coat and get no parts.
- Walk: a slow lateral four-beat walk, about 1 m/s, the head nodding with each forefoot; the run is a gallop, up to about 17 m/s.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The defensive ring is the mod's AI (adults face outward around the
  calves, bulls in front), not an animation.
- Before a charge a bull rubs the gland in front of its eye against a
  foreleg and bellows, then lowers its head; rivals back off about
  20 m and run head-on into each other. So `warn` is face rubbing,
  head low and a pawing forefoot; the rush is the `run` with the head
  low; `attack` is one head-low butt with an upward hook.
- The idea's "eat_ground" is `graze` (the vocabulary's name for a plant
  eater: head down, pulling and chewing). In winter it digs through snow
  with the forefeet to reach plants: `dig`, planned.
- The idea's "idle" is `breathe` and `sway`; with no visible ears or
  tail it has no flick or swish. Blinking is a texture swap.
- It lies on its folded legs, chest down, head low or resting forward,
  getting down and up as cattle do (forelegs first down, hind end first up).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `head` nod; `skirt_right`, `skirt_left`, `beard` follow |
| `run` | fleeing, chasing, the charge's rush | four legs in a gallop; `body` heave; `head` low; `skirt_right`, `skirt_left` flare out and flap |
| `breathe` | standing | `body` swells and settles; the skirts with it |
| `sway` | standing | `head` drifts and nods; `beard` after it |
| `graze` | standing on grass, at random | `head` down to the ground, `neck` (a filler hidden in the chest) after it, chewing nods, up again |
| `sleep` | night, resting | legs fold, `body` down onto the chest, `head` low; slow breathing; up hind end first |
| `warn` | player close to the herd | `head` rubs down a `front_leg_right`, lowers; `front_leg_left` paws |
| `attack` | the hit, in reach | `head` dips, drives forward on the `neck` and hooks up; over standing or a gait |

## Gait

- Walking speed: a lateral-sequence walk (hind foot, then the forefoot
  of the same side), about 1 m/s (general knowledge, not sourced). Fast:
  a transverse gallop, up to 60 km/h (Wikipedia). A trot between them
  is likely, as in cattle, but planned, not made now.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

Gallop (`run`), unsure of the exact phases (no footage measured); the short
duty and a 34 degree swing give a 2.65 block stride, so the clip travels
the plan's 9 blocks/s at 3.4 strides a second (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.28 |
| `hind_leg_right` | 0.10 | 0.28 |
| `front_leg_left` | 0.45 | 0.28 |
| `front_leg_right` | 0.55 | 0.28 |

With the step: the body dips onto each forefoot, the head nods after it,
and the hair skirt swings late and small, side to side.

## Forms and coats

Checked against en.wikipedia.org "Muskox" (read 2026-12-09); "not
sourced" marks general knowledge.

- **Sexes:** both have horns. Not sourced: the bull's horn bases meet
  in a broad boss over the forehead, the cow's are thinner with hair
  between them. Cows are smaller (135-200 cm long against 200-250 cm).
  Visible at a few blocks: the form `female`, offered.
- **Old:** nothing on the page; not made.
- **Season:** not on the page. Not sourced: the underwool (qiviut) is
  shed in spring and early summer and hangs in pale ragged patches
  (`refs/front_moult.jpg`). A coat `moult` would be new to the
  vocabulary; made. The calf keeps its own coat in it: it does not moult in its first spring
  (not sourced).
  The owner asked (2026-12-09) for a darker and a lighter coat with the moult between them, as
  seasons: `winter`, the fresh full coat, darker, and `summer`, the guard hair bleached by the
  sun, lighter (not sourced; `summer` new to the vocabulary). The main coat stays between them.
- **Morphs:** "rare white muskoxen" are seen in one sanctuary; too rare,
  not made.
- **Place:** nothing on the page; not made.
- **Juvenile:** a full-sized young looks like an adult; not made.
- **Young:** calves are born April to June and keep up with the herd
  within hours (Wikipedia). Not sourced: no boss and only horn buds,
  a short dark coat, larger head and longer legs. The form `young`, from
  the idea.
