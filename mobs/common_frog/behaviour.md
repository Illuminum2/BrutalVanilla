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
| `eat_ground` | prey nearby | `body` short lunge; `head` dips; `jaw` drops; `tongue` out and back; `jaw` gulp |
| `croak` | now and then, spring nights | `jaw` (the throat) swells two or three times; `head` tilts up a little; `body` pumps |
| `sleep` | night, resting | `body` presses flat; legs drawn tight; `head` lowers; `jaw` breathing slows |

## Gait

- Walk: short hops, about 0.5 blocks each, the frog sitting most of the
  cycle. Run: long leaps of about 1.5 blocks; it switches near
  1.5 blocks per second (a guess scaled from the real frog's 0.3 m hops
  and 0.7 m leaps; the game sets its speeds). Both are a bound: the hind
  legs move together, the front legs together, front feet landing first.
- Unsure: whether the gait tool keys a body in the air; that is for the
  animation stage.

The walk (0 = front feet land):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `front_leg_right` | 0.00 | 0.70 |
| `front_leg_left` | 0.00 | 0.70 |
| `hind_leg_right` | 0.10 | 0.70 |
| `hind_leg_left` | 0.10 | 0.70 |

With the step: the body pitches nose-up at the push and nose-down at the
landing, flies in a low arc (0.80 to 1.00, all feet off the ground) and
the head stays level with the body.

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
