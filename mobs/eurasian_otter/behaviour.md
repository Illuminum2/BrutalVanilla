# Eurasian otter: behaviour

## Summary

- A long, low, sleek brown otter with a pale throat and a thick tapering tail that lives at the water's edge and hunts fish under water.
- Walk, run and swim, breathing and a small sway while it stands, a sniff now and then, sitting up on its hind legs to look round, eating a fish on the bank and curling up to sleep.
- Reads from far by its long body close to the ground, the flat broad head with small ears, and the long tail as thick as the body where it starts.
- The long back arches with each step and much more in the bound; the tail follows late and low, never held up.
- Walk: a lateral four-beat walk with the back slightly humped, 16 degrees of leg swing; a humping half-bound when hurrying or fleeing.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Swimming at the surface, only the head and the top of the back show;
  the hind feet paddle in turn and the front paws are tucked to the chest.
  Fast under water, the legs lie back and body and tail undulate up and
  down. One `swim` clip shows the paddle with a small undulation of body
  and tail, so it reads at the surface and under water.
- It eats small prey in the water but carries larger fish to the bank,
  pins them with the front paws and eats them head first, chewing with
  the head turned to the side: `eat_ground` with the front paws planted.
  The strike on swimming prey is the same clip over `swim`: it stays with
  its prey while it bites.
- It sits up on its hind legs, front paws hanging, to look over the bank
  (`lookout`), and sniffs the air often (`sniff`).
- The ears are small and close to the head and barely move: no ear parts,
  no `ear_flick`; painted.
- It sleeps curled up, the tail round the nose. Made as on the belly with head and tail curled round
  to the left: one body box cannot lie on its side and curl.
- Sliding down mud and snow and play are real (most in cubs) but need a
  belly-down pose and a new name in the vocabulary: wanted later.
- Blinking is a texture swap (`eurasian_otter_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` dips and humps a little; `head` low, small nod; `tail` follows |
| `run` | fleeing, hurrying | four legs, hind together, front staggered; `body` arches and stretches; `head` level; `tail` waves |
| `swim` | in water | hind legs paddle in turn; front legs tucked; `body` and `tail` undulate up and down; `head` up |
| `breathe` | always (ambient) | `body` widens and narrows |
| `sway` | always (ambient) | `head` drifts to each side and nods |
| `sniff` | now and then (gesture) | `head` lifts, quick small nods |
| `lookout` | now and then, at a noise | `body` tips up on the hind legs; front legs hang; `head` turns in jerks; `tail` props behind |
| `eat_ground` | food on the ground | front legs planted; `head` down, bites, chews turned to the side (the loop); `body` low |
| `sleep` | going to sleep | lies down on the belly, `head` and `tail` curled round to the left; slow breathing (the loop); uncurls, stretches, shakes |

## Gait

- Walking: lateral-sequence walk (a hind foot, then the fore foot of the
  same side), the back slightly humped. Hurrying and fleeing: a
  half-bound, the hind feet landing together, the front feet staggered,
  the back arching and stretching (the mustelid gallop).
- Speeds (general knowledge, not measured): walks at about 0.5 to 1 m/s,
  bounds at up to about 3 m/s on land; swims at about 1 m/s, faster in
  short bursts. So walk below about 1 block/s, `run` above. The game sets
  its own speeds: the plan's run is 2.6 blocks/s, so a bound is 1.0 block
  in 0.385 s, 2.6 bounds a second (#253). It swims at the plan's 2.6
  blocks/s too: each hind foot sweeps 41 degrees either way, five strokes
  a second, in turn, pushing back past the body as fast as the game moves
  it; body and tail undulate once per two strokes (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the long body dips a little towards each planted hind
foot, the head nods small and stays low, and the tail swings late and
small behind, its tip near the ground.

## Forms and coats

- Sexes: the male is larger, otherwise alike; size alone is not a form. Not made.
- Old: no visible sign of age. Not made.
- Seasons: the coat is brown the year round. Not made.
- Morphs: pale animals are rare exceptions. Not made.
- Place: coastal otters (Shetland, Norway) look the same as river otters. Not made.
- Full-sized young: look like adults. No `juvenile`.
- Young: cubs follow the mother for about a year and are often seen: rounder head, shorter snout and tail, fluffier, greyer fur. The form `young`, as the idea says.
