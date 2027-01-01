# Sand cat: behaviour

## Summary

- A small pale desert cat, derived from the domestic cat's build: a broad flat head with large ears set low and wide, short legs, furred soles.
- A night hunter that finds prey by ear: it stops with the head held low to listen, then stalks, or digs the prey out of the sand.
- When a player comes near it presses itself flat and still, then bolts in a fast, low gallop.
- Ears flick and the tail tip twitches (gestures); it sleeps curled up in its burrow by day.
- Walk: a fast lateral four-beat walk, low on short legs with the belly near the ground and the tail held low; a gallop when running.

## Behaviour

What the idea leaves open, or where the real animal differs:

- The sand cat is barely smaller than a domestic cat (head and body 39 to 52 cm, shoulder 24 to 36 cm, tail 23 to 31 cm, 1.5 to 3.4 kg) but looks lower and wider: short legs, a flat wide skull, ears whose bases sit on the sides of the head. Modelled at about twice life, as the domestic cat, and a little smaller than it.
- Unlike the domestic cat it does not carry the tail up: the tail is held low and level behind, in the walk too. It is ringed, with a black tip.
- Listening: it stops and sinks into a low crouch, the head stretched forward and the ears pricked, and holds still; the ears swing to a sound and the head turns and tilts after them; then it moves on, stalks, or digs.
- Digging: fast scrapes with the forepaws in turn, the nose down at the hole; the same motion digs prey out and digs the day burrow.
- Hiding: at a threat it drops flat on the ground, chin down and ears flat, and stays motionless; when the threat comes too close it bolts (the game cuts into `run`).
- It is not aggressive to players and rarely fights; cornered it swats and bites. It catches prey with a short pounce and eats it crouched over it. Resting, it grooms like any cat.
- It drinks almost never and is out at night; sleeping by day in a burrow, curled up as a domestic cat.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` and `rump` low, roll slightly; `head` level and forward; `tail` low, swaying, `tail_tip` late |
| `run` | fleeing, chasing | four legs in a gallop; `body` and `rump` flex and extend; `head` low; `ear_*` back; `tail` streaming back |
| `stalk` | approaching prey | legs bent under, belly almost on the ground; `head` low and forward; `tail` low, `tail_tip` twitching |
| `breathe` | always (ambient) | the chest (`body`) swells and settles |
| `sway` | always (ambient) | `head` drifts, nods and tilts a little |
| `ear_flick` | at random (gesture) | one ear swivels out and back |
| `tail_swish` | at random (gesture) | `tail_tip` flicks to one side |
| `listen` | stopping at night, hunting | `body` sinks low on the legs, `head` low and forward, `ear_*` pricked; ears then head turn to each side and back (loop) |
| `dig` | prey under the sand, making the burrow | `body` low at the front, `front_leg_*` scrape in turn, `head` down, `tail` low (loop) |
| `hide` | a player or predator near | whole body flat on the ground, legs folded, `head` and chin down, `ear_*` flat, `tail` flat; dead still (loop); gets up |
| `sleep` | by day, in the burrow | lies down, curls up nose to tail; slow breathing (loop); gets up, stretches, yawns |
| `eat_ground` | eating prey | crouched, `head` down, chewing with the head tilted (loop) |
| `pounce` | catching prey after listening or stalking | crouch, `rump` wiggles (loop), hind legs push, front legs reach; lands on the forepaws; `tail` swings for balance |
| `attack` | the hit, when cornered or killing prey | the front dips, `front_leg_right` swats, `head` bites down; ears flat |
| `groom` | resting | sits, lifts `front_leg_right` to the mouth, licks it, wipes it over the face (loop), puts it down, stands |

## Gait

- Walk: lateral sequence, as in all cats; the sand cat's walk is low and quick, the legs short, the back near the ground. Running is a gallop (half-bound), in short sprints. A trot is left out, as for the domestic cat.
- Speeds (general knowledge, not measured): walk about 0.7 m/s, sprints up to about 30 to 40 km/h. It covers up to 5 to 10 km a night. The game sets its own speeds. The clips' natural speeds, stride over cycle: `walk` 0.345 blocks in 0.8 s (0.43 blocks/s, swing 24 degrees), `run` 2.38 blocks in 0.32 s (7.4 blocks/s, swing 50, each foot down 18 % of the cycle; the long stride keeps the legs from whirring at the plan speed).
- `stalk` is played by time: its feet stay planted when the mob moves 0.20 blocks per 2.0 s cycle, 0.10 blocks/s (swing 14 degrees, the body 1.2 texels low).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.62 |
| `front_leg_left` | 0.25 | 0.62 |
| `hind_leg_right` | 0.50 | 0.62 |
| `front_leg_right` | 0.75 | 0.62 |

With the step: the shoulder blades roll with each front foot, the head stays level and steady, the tail sways a little at its base and the tip follows late. The duty factor is a little below the domestic cat's 0.65 for the quicker walk; this is an estimate, not a measurement.

## Forms and coats

- Sexes: males are a little larger; a difference of size the game scales. No form.
- Old: no visible sign at a few blocks. No form.
- Season: the winter coat is longer and denser (hairs up to 5 cm) and greyer. Not made for now (concept, note 1).
- Morphs: none; all sand cats are sandy to pale grey.
- Place: Central Asian animals are greyer with fainter markings, Arabian ones paler; close enough to the main coat and the winter coat. No coat.
- Full-sized young: looks like the adult. No coat.
- Young: kittens are met at the burrow; a large head, short legs, and darker, clearer spots and bands than the adult. The form `young`.

## Contributor decisions

- No black on the ears (texture, note 3): real sand cats have small black ear tips; left out as asked.
- Ear tufts, 1x1 planes on the ears' outer top corners, to make the ears look sharper (texture, notes 4 and 5): real sand cats have no ear tufts, the lynx's and caracal's mark.
