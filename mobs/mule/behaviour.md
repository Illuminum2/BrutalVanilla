# Mule: behaviour

## Summary

- The rework of vanilla's mule: a calm, sure-footed farm animal, saddled, ridden and given a chest as in vanilla.
- It reads as a horse's body and legs with a donkey's long ears, heavy straight head, short upright mane, and a horse-like tail only a little thinner (the contributor chose it over the idea's thin tail).
- Animations: `walk`, `trot`, `run`, `graze`, `sleep` and the kick (`attack`); standing is the rest pose with `breathe` and `sway`, and `ear_flick` and `tail_swish` on top.
- The long ears are its liveliest part: they follow late in every step and flick on their own.
- Walk: a four-beat lateral-sequence walk up to about 1.6 blocks per second, a trot up to about 4, a gallop up to about 11.

## Behaviour

Only what the idea leaves open, or the real animal does differently:

- A mule is sterile and never wild: every mule is bred from a donkey jack and a horse mare, so there are no herds of its own; it stands alone or with the farm's horses and donkeys. The game keeps vanilla's behaviour; the model only needs to look right alone.
- Sure-footed means short, careful steps and a level head, not a slower gait: the walk is the horse's four beats with less reach and less head nod.
- The backward kick when crowded is real (mules kick hard with both hind legs, or one cow-kick to the side). It is made now as `attack`, the both-hind-legs kick, as the contributor chose; whether the game lets it hurt is the game's call.
- An untamed mule throws its rider in vanilla (the horse's rearing); the idea names no `rear`, so it is left planned.
- Like a horse it dozes standing and lies down only for short deep sleep, legs folded under; `sleep` is that lying pose.
- Grazing takes most of the day; `graze` moves neck and head and lets `walk` carry the legs.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly, or grazing on the move | four legs, each with a lower leg at the knee or hock (`front_shin_*`, `hind_shin_*`); `body` bob; `neck` and `head` nod a little; `ear_left`, `ear_right` and `tail` follow late; the short upright `mane` moves only with the neck |
| `trot` | hurrying, or ridden at middle speed | diagonal leg pairs; `body` bounces; `head` steady; ears and `tail` bounce |
| `run` | fleeing, or ridden at full speed | four legs in a gallop; `body` stretches and gathers; `neck` and `head` reach; ears back; `tail` streams |
| `graze` | standing or walking on grass, at random | `neck` and `head` down to the grass, a pull and chewing (the loop), up again |
| `sleep` | night, resting | lies down front end first, legs folded under, head low; slow breathing (the loop); gets up front end first and shakes |
| `attack` | crowded or hit from behind | weight onto the forelegs, `neck` and `head` down, ears back; both hind legs (with shins) lash back and return; `tail` swings up |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in about 2.5 s |
| `sway` | always (ambient) | `head` drifts a little to each side and nods |
| `ear_flick` | at random, every 3 to 10 s | one long ear swivels back and returns |
| `tail_swish` | at random, every 4 to 12 s | `tail` swishes to one side and back, `tail_hair` late |

## Gait

- Walk: a four-beat lateral-sequence walk, each hind foot landing a
  quarter cycle before the front foot of its side, up to about 1.6
  blocks per second (a mule walks at about 5 to 6 km/h).
- Trot: a two-beat trot on diagonal pairs, about 2 to 4 blocks per
  second, with a short float between the beats.
- Run: a transverse gallop from about 5 up to about 11 blocks per
  second, a little slower than the horse. Speeds are general knowledge,
  not measurements; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: a small nod of head and neck at each front footfall
(smaller than the horse's), a slight barrel roll, ears and tail late.

## Forms and coats

- **Sexes:** john and molly look alike at a few blocks. No form.
- **Old:** greying around the eyes, too small to show. No form.
- **Season:** the winter coat is longer and duller, not another colour. No coat.
- **Morphs:** a mule takes its colour from the mare: the main coat is
  dark reddish brown (bay-brown) with a pale tan muzzle, eye rings and
  belly; also near-black, chestnut (sorrel), grey, dun and spotted.
  Made: `dark` (the idea's), `red` (chestnut) and `grey`, as the
  contributor chose; dun and spotted are not made.
- **Place:** colour does not follow place. No coat.
- **The young a player meets:** the foal, long-legged, short-bodied, big
  ears and a fuzzy coat. Form `young`.
