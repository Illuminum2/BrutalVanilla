# Domestic cat: behaviour

## Summary

- A small, supple house cat, the rework of vanilla's cat and the base the small wild cats are derived from.
- Supple spine: chest and rump are two parts, so it can sit upright, curl up asleep, stalk low, rub along a leg and stretch its back in the gallop.
- Its own motions: sits with the tail round its feet, grooms a forepaw over its face, stalks with the tail tip twitching, sleeps curled up nose to tail.
- Ears flick and the tail tip twitches (gestures); turning head and ears is the game's; blinking is a texture swap.
- Walk: a lateral four-beat walk with the tail held up and the head level, a gallop when running.

## Behaviour

What the idea leaves open:

- A cat carries its head level and very steady in the walk; the shoulder blades roll, the body hardly bobs. The hind legs are a little longer than the front ones; in the model the back is level, as the rump's longer thighs are folded more.
- Tail up (vertical, tip curved forward) means a calm, friendly cat; in the run it streams out behind, in the stalk it is held low with only the tip twitching.
- Sitting: haunches down, hind legs folded under, front legs straight, chest upright, tail curled round to lie over the front feet. A tamed cat holds it on command; in the hold it only breathes, blinks and twitches an ear.
- Grooming is done sitting: it licks a forepaw, wipes it over the face and behind the ear, licks again.
- Sleep: lies down on its side curled into a ring, head tucked down to the hind feet, tail over the nose. Gets up slowly with the cat stretch: forelegs out, rump high, then a yawn.
- Greeting: a tamed cat rubs its cheek and flank along a player's leg or a post, tail up.
- Hunting: stalks low, then pounces (crouch, a wiggle of the hind end, a short leap); it kills small prey with a bite at the neck. A hit on a mob is a quick forepaw swat and bite.
- Climbing: from a dog or a wolf it goes up the nearest tree in bounds, watches from the crown, and climbs down again once that is gone, in the game head first as every climber. After a squirrel it goes up the trunk, but not out on the thin branches, and gives up after 15 seconds. The speeds are estimates.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` and `rump` roll slightly; `head` level; `tail` up, swaying, `tail_tip` late |
| `run` | chasing, fleeing | four legs in a gallop; `body` and `rump` flex and extend the back; `head` low; `ear_*` back; `tail` streaming back |
| `stalk` | approaching prey | legs bent under, body low; `head` low and forward; `tail` low and still, `tail_tip` twitching |
| `climb` | on a tree trunk | `body` low and level, turned to the bark by the game; one leg after the other, splayed round the trunk, reaches ahead and grips; `head` a little up; `tail` straight out behind |
| `scramble` | on a tree trunk, from danger | as `climb`, both forelegs and then both hind legs in bounds; `ear_*` back |
| `breathe` | always (ambient) | the chest (`body`) swells and settles |
| `sway` | always (ambient) | `head` drifts, nods and tilts a little |
| `ear_flick` | at random (gesture) | one ear swivels its opening out and back, then a smaller second twitch |
| `tail_swish` | at random (gesture) | `tail_tip` flicks to one side |
| `sit` | ordered to sit, resting | `rump` down, `hind_leg_*` folded, `body` upright, `head` level; `tail` and `tail_tip` curl round the feet (loop: breathing, an ear twitch) |
| `groom` | resting | sits, lifts `front_leg_right` to the mouth, licks it, wipes it over the face (loop), puts it down, stands |
| `sleep` | night, on a bed | lies down on its side, curls up: `body` rolled, `rump` bent round, `head` tucked, `tail` over the nose; breathing (loop); gets up, stretches, yawns |
| `eat_ground` | eating | crouched, `head` down, chewing with the head tilted to one side (loop) |
| `pounce` | catching prey | crouch, `rump` wiggles (loop), hind legs push, front legs reach; lands on the forepaws; `tail` swings for balance |
| `rub` | greeting a player it trusts | `head` tilts and rubs the cheek along, then `body` and `rump` lean and slide by; `tail` up, its tip curled (loop) |
| `attack` | the hit | the front dips, `front_leg_right` swats, `head` bites down; ears flat |

## Gait

- Walk: lateral sequence (a hind foot, then the fore foot of the same side), as in all cats. Trot at middle speed, a gallop (half-bound: the hind feet land close together, the fore feet one after the other) when running. The trot is left out; `run` is the gallop.
- Speeds (general knowledge, not measured): walk about 0.6 m/s, trot about 1.5 m/s, gallop from about 2.5 m/s up to 13 m/s in a sprint. The game sets its own speeds. The clips' natural speeds, stride over cycle: `walk` 0.37 blocks in 1.0 s (0.37 blocks/s, swing 22 degrees), `run` 2.28 blocks in 0.30 s (7.6 blocks/s, swing 48, each foot down 22 % of the cycle; the longer stride keeps the legs from whirring at the plan speed).
- `stalk` is played by time: its feet stay planted when the mob moves 0.24 blocks per 2.0 s cycle, 0.12 blocks/s (swing 14 degrees, the body 1.5 texels low on legs drawn up into it).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulder blades roll with each front foot, the head stays level (a cat's head moves least of all), the tail sways a little at its base and the tip follows late. The phase offsets are the textbook lateral walk; real cats vary between 0.2 and 0.3 for the fore foot.

## Forms and coats

- Sexes: a tom is larger with broader cheeks; a difference of size the game scales. No form.
- Old: no visible sign at a few blocks. No form.
- Season: a thicker winter coat, no colour change. No coat.
- Morphs: the cat's coats are its morphs: brown tabby (main), black, red (ginger tabby), white, calico, tuxedo, siamese, grey. All made, as the idea asks.
- Place: siamese in warm villages, grey in cold ones; part of the morphs above.
- Full-sized young: looks like the adult. No coat.
- Young: kittens are met in villages; a large head with small ears (1x1x1, notes 25 and 26), blue eyes in every coat (real kittens until 7 to 12 weeks, note 27), short legs, a thin short tail. The form `young`.
