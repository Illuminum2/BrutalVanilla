# Brown-throated sloth: behaviour

## Summary

- A small, round, shaggy grey-brown sloth with a smiling dark-striped face, long arms and three hooked claws, slow in everything it does.
- In the trees it climbs trunks and hangs back-down under a branch; on the ground it can only drag itself on its belly.
- Its own motions: hanging under a branch, pulling leaves to its mouth with one arm, and a slow swipe of a foreclaw when hurt.
- It swims surprisingly well, with a slow front crawl of the long arms.
- Walk: a belly crawl in four beats, the long front claws hooking forward one at a time, 0.06 blocks per second (stride 0.164 blocks in 2.7 s).

## Behaviour

What the idea leaves open, or the real animal does differently:

- Its rest pose on the ground is a low sprawl: belly almost down, arms
  splayed forward and out, legs out to the sides. It cannot stand on its
  legs, so there is no run: hurrying is the crawl played a little faster.
- Hanging is an action: under a branch, it sinks from it back down until it
  hangs by its claws (the loop section, the head turning slowly), and draws
  itself up again. It gets there by `climb`, upside down along the branch.
  Both clips are flat, and the game turns the mob to the branch.
- No ears or tail as parts: both are tiny and hidden in the fur, so they
  are painted. Blinking is a texture swap.
- Looking far round is the game's head turn; it may turn further than for
  other mobs.
- It sleeps curled into a ball, head tucked to the chest and the arms
  over it.
- The hiss and the scratch of the idea come later (`[planned]`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | front legs hook forward and pull in turn, hind legs push weakly; `body` drags low and rolls a little; `head` swings with each pull |
| `breathe` | always, on top (ambient) | `body` swells slowly, one breath in 3 s |
| `sway` | always, on top (ambient) | `head` drifts 3 degrees to each side, very slowly |
| `climb` | on a tree trunk | the limbs reach ahead one at a time, slowly; `body` flat on the bark, as in the crawl; `head` turns a little |
| `hang` | in a tree, resting | way in: `body` sinks from the branch, the claws of all four legs hold; hanging (the loop): `head` turns slowly; way out: draws itself up |
| `browse` | eating | one front leg reaches up and out and pulls back to the mouth; `head` looks up at the twig, turns to the claws and chews in small nods (the loop: two pulls) |
| `swim` | in water | front legs crawl in turn, wide and slow; hind legs trail; `head` up |
| `sleep` | tired | way in: `body` arches, `head` tucks down, hind legs draw in, then the front legs fold across each other over the head; asleep (the loop): slow breathing; way out: uncurls, stretches one arm |
| `attack` | hurt or cornered | one front leg lifts and sweeps slowly across, the claws hooked; `head` raised |

## Gait

- On the ground: a slow crawl in four beats (lateral sequence), the belly
  near or on the ground. No faster gait. Speeds are estimates (about
  0.05 to 0.07 metres per second on the ground), not measured; the duty
  factor is my guess from footage of sloths in trees and is unsure.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.75 |
| `front_leg_left` | 0.25 | 0.75 |
| `hind_leg_right` | 0.50 | 0.75 |
| `front_leg_right` | 0.75 | 0.75 |

- Climb: the walk's footfall order and duty, 1.28 s a cycle; a gripping
  limb slides 4 texels back along the body, so the claws hold still on
  the bark at 0.26 blocks per second, the plan's climb (the young's
  shorter slide: 0.17). The game plays the climb by time, so the claws
  match the bark only at that speed.
- Swim: played by time. The arms crawl in turn, 75 degrees either way,
  1.2 s a cycle (was 22 degrees and 2.4 s), so at the plan's 0.43 blocks
  per second the pulling arms move back past the body as fast as the
  game moves it (#253).

With the step: the body rolls towards the pulling arm and the head swings
a little towards it; nothing else moves.

## Forms and coats

- Sex: shows. The male has a bright orange patch with a dark stripe
  between the shoulders; the main model is the female, `male` a form.
- Age: the young clings to the mother for months, with a larger head and
  short limbs: `young` a form. Riding on the mother is the game's.
- Colour morphs: individuals range from grey to brown; `pale` for drier
  forest. Algae make the long fur greenish in wet places: not made
  (the contributor's choice). No season coat, no place coat.
