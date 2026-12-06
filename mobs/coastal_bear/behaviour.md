# Coastal bear: behaviour

## Summary

- The largest brown bear, sleek and heavy-bellied, that fishes for salmon standing in streams and swims well.
- First version: the ten wanted animations plus attack, with a plunge into the water for catching fish (`pounce`).
  Moved to the layered animations (owner's request on the pull request): standing is the ambients
  `breathe` and `sway` with the gesture `ear_flick`; sleep is one action.
- Reads by its size, the massive broad head, short smooth fur with no ruff or fringe and a belly that hangs low.
- Ears and tail only follow the body, late and small; the short fur has no moving planes.
- Walk: a slow lateral four-beat walk up to about 1.5 blocks/s, a gallop when charging or fleeing, a paddle in water.

## Behaviour

What the idea leaves open, or the real animal does differently:

- **Fishing** is mostly waiting: the bear stands in the current, head low,
  watching, then plunges: a short leap forward, both front paws pinning the
  fish, the head following to bite, and up again. Here it is `pounce`
  (the vocabulary's leap with the front paws reaching). The fish is drawn
  by the game; the bear then eats it on the bank with `eat_ground`,
  holding it down with a paw.
- **Swimming** is a dog paddle: the body low, only the head and the top of
  the back above water, the head held up, all four legs paddling in turn.
- **Rear** is to look and scent, as in the other bears, not a threat.
  Its bluff charge is the `run` (the same gallop, stopping short is the game's), so it has no
  `charge` of its own.
- **Blocky, not 3D pixel art** (the owner's rule, PR #72): its bulk comes
  from a few well-sized boxes, a deep chest and a heavy belly-and-rump box,
  legs as plain columns; claws, muzzle and the sleek fur are painted. No
  more boxes than the forest bear (16) without a reason; the mountain
  bear's 61 are not the measure.
- Bears at a stream keep their distance from each other; that is game
  logic, not an animation.
- Sleep is on the belly, head on the front paws, as the mountain bear.
- Blinking is a texture swap (`coastal_bear_blink`).
- Main coat: a warm, slightly reddish mid-brown, lighter than the forest bear.
- Forms: `old` from the idea. Females are about a quarter smaller but look
  alike: no form. Coats: `dark` (chocolate, nearly black), as agreed.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and roll; `head` low nod; `ear_left`, `ear_right`, `tail` follow |
| `run` | charging (also the bluff charge), fleeing | four legs in a gallop; `body` heave; `head` level |
| `swim` | in deep water (a gait played by time, about 1 m/s) | four legs paddle; `body` low and level; `head` up, a small nod |
| `breathe` | always (ambient) | `body` width, one breath in 2.5 s |
| `sway` | always (ambient) | `head` drifts and nods |
| `ear_flick` | at random, every 3 to 10 s (gesture) | one ear |
| `pounce` | standing in a stream with fish | `body` and `head` low, watching (the loop); a leap forward; front legs reach and pin; `head` plunges, back up |
| `eat_ground` | after a catch, food on the ground | `front_leg_right` holds down; `head` tearing jerks, chewing nods (the loop) |
| `rear` | player in sight, now and then | `body` up about the hips; hind legs planted; front legs hang; `head` sniffs (the loop) |
| `attack` | player close | `front_leg_right` swipes out and down; `body`, `head` lean in |
| `sleep` | night or rest | lies down on the belly; asleep, slow breathing, an ear twitch (the loop); head up and a look round, gets up (the hurry stretch), stretch, shake |

The head turning to look is the game's, on top of every clip.

## Gait

- Walking: a lateral-sequence walk (hind foot, then the fore foot of the
  same side), about 1 to 1.5 m/s; the heaviest bear, so the calmest swing.
- Running: a gallop, the front feet landing close together (transverse or
  rotary is not sure). Brown bears reach about 13 m/s in short bursts.
  The amble in between is left out; the game sets its own speeds.
- Swimming: a paddle at about 1 m/s, the legs roughly in walk order.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the body dips onto each front foot, the shoulders roll, the
head nods after each front footfall, and the
tail and ears follow late and small.
