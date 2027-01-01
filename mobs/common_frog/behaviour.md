# Common frog: behaviour

## Summary

- A squat orange-brown frog that sits dead still with its hind legs folded, the throat fluttering, and hops off in single leaps.
- Animations: the short hop and the long leap, frog kicks in water, the throat's breathing, the tongue shot, the croak and sleep.
- Reads from far by the broad flat head with bulging eyes on top, the wide mouth and the long folded hind legs.
- The tongue shot opens the jaw first, so the tongue never pops out of the skin; the croak swells the throat a little, as the real frog's vocal sacs sit inside.
- Walk: short hops, the hind legs pushing together; it leaps far when fleeing, about 1.5 blocks a jump.

## Behaviour

What the idea leaves open:

- Standing is the rest pose with `breathe`: the throat flutters fast
  (buccal pumping, a few times a second), the flanks swell slowly now
  and then. A frog holds dead still, so there is no `sway`; head turns
  are the game's.
- The real frog walks on land only now and then, slowly; nearly all its
  moving is hopping, so the walk is a short hop, as the idea says.
- Eating is the tongue shot at small prey on the ground (slugs, worms,
  insects: what the real frog mostly eats), so it is `eat_ground`. The
  game plays the same clip for vanilla's tongue at small slimes.
- Croak: common frogs call quietly in spring, mostly floating in the
  pond. Their paired vocal sacs are inside the throat, so the throat
  swells only a little. A gesture, so it plays sitting or swimming.
- Sleep: frogs do not lie down; it presses flat, legs drawn tight,
  eyes shut, breathing slower.
- Blinking is a texture swap (`common_frog_blink`).
- Parts beyond the rig's: `jaw` (the lower jaw, hinged at the back of
  the head), `tongue` inside it (no throat box, contributor's note 4:
  the jaw's pale underside is the throat, and the jaw swells down for it),
  `hind_foot_right` and `hind_foot_left` (shank and long foot, so the
  hind leg folds and stretches), and `tail`, empty in the adult and the
  tadpole's whole tail.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | hind legs and feet push together; front legs together; `body` pitches up and arcs |
| `run` | fleeing, into water | as the walk, longer: hind legs and feet stretch straight out behind, front legs reach forward |
| `swim` | in water | hind legs and feet kick back together and fold; front legs along the body; `tail` waves (tadpole) |
| `breathe` | always | `jaw` (the throat) swells down and back fast; `body` slow swell |
| `eat_ground` | prey nearby | `head` dips to watch; the loop: sits still watching, then `head` snaps up as `jaw` drops, `tongue` out and back, `jaw` gulp; `head` back to rest |
| `croak` | now and then, spring nights | `jaw` (the throat) swells two or three times; `head` tilts up a little; `body` pumps |
| `sleep` | night, resting | `body` presses flat; legs drawn tight; `head` lowers; `jaw` breathing slows |

## Gait

- Walk: short hops of 0.5 blocks, 0.6 s a hop (natural speed 0.83
  blocks per second), sitting 60 % of the cycle. Run: leaps of
  1.5 blocks, 0.88 s a leap (1.7 blocks per second, the plan's speed,
  #253), sitting 56 %: 0.39 s in the air, then 0.49 s on the ground. The
  game switches between them by speed. Hop lengths are scaled from the
  real frog's 0.3 m hops and 0.7 m leaps.
- Both are a hop: all four feet land together and push off together,
  which is what reads at this size. The real frog's front feet land a
  moment before the hind ones; that is left out.
- The gait tool cannot key a hop (its legs hang straight down, one box
  each), so the hop is a timeline. While the frog sits, the body slides
  back under its planted feet exactly as fast as the ground goes by. In
  the air it travels forward again in a sine arc (2.5 texels high in the
  walk, 4.5 in the run). The play data reads the strides 0.5 and 1.5
  back from the feet. Slide and sink are 0.
- Swim: the frog kick, both hind legs together, 1.4 s a cycle, played
  by time. The kick takes 0.47 s (was 0.3), so at the plan's 0.86
  blocks/s the feet push back past the body as fast as the game moves it
  (#253). The tadpole swims with its tail and has no feet to match.

The walk and the run (0 = all feet land):

| leg | touch-down (0-1) | duty factor (walk / run) |
|---|---|---|
| `front_leg_right` | 0.00 | 0.60 / 0.56 |
| `front_leg_left` | 0.00 | 0.60 / 0.56 |
| `hind_leg_right` | 0.00 | 0.60 / 0.56 |
| `hind_leg_left` | 0.00 | 0.60 / 0.56 |

In the air: the nose goes up at the push (6 degrees in the walk, 18 in
the run) and down as it comes in. The arms swing forward for the
landing. The hind legs stretch out behind: straight back in the run; in
the walk only part-way, feet kept level so the toes clear the ground.

## Forms and coats

- Sexes: alike at a few blocks (males have thumb pads and, in spring, a
  bluish throat; females are a little larger): no form.
- Old: looks like an adult: no form.
- Season: only the breeding male's bluish throat for a few weeks: not
  made, too small to read and the sexes are one model.
- Morph: real common frogs range from olive and yellow to brown, reddish
  and near-black in one pond; the main coat is the idea's orange-brown.
  A `dark` morph was offered: not made, the contributor chose warm and
  cold only.
- Place: the idea's `warm` (pale grey-white) and `cold` (green), the
  biome colours vanilla's frog has, which the game needs for its frogs:
  made, as new place coats.
- Juvenile: a froglet looks like a small adult: no coat, the game scales.
- Young: the tadpole, a round body with a flat tail, swimming only:
  made as `young`, with empty leg groups (no legs, as the idea; the
  contributor chose that over hind-leg buds). It shares the adult's clips
  and the game plays only `swim` and `breathe` on it.
