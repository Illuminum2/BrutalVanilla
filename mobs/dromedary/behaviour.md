# Dromedary: behaviour

## Summary

- A calm, tall desert mount that replaces vanilla's camel: one hump, a long S-curved neck, long legs on broad pads, ridden by two.
- Animations: walk, run, kneel and sleep, browse, graze, dash; breathe and sway; the gestures ear_flick and tail_swish.
- Kneeling is its mark: front knees down first, then the hind legs, onto the chest pad; up again hind end first, then the front.
- It chews almost all the time it is not moving, with the jaw grinding sideways, in browse and while kneeling.
- Walk: a pace-like walk, the two legs of one side close together so the body rolls, about 1.2 blocks per second; it paces faster to run.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is an adult in the sandy coat; the sexes look alike.
- Kneeling (`kneel`): the vocabulary's `sit` is sitting on the haunches
  with straight front legs, which a camel never does. It folds all four
  legs and rests on a hard chest pad and its knee pads. So every leg has
  a knee (a `shin` part below it), and `kneel` is a new action in the
  vocabulary; the vanilla camel's sit plays it.
- Chewing: a dromedary chews cud for hours, the lower jaw grinding from
  side to side. It needs a `jaw` part. It is the loop section of
  `browse` and `kneel`, not a gesture of its own (a gesture lasts at
  most 2 s).
- Eating: it browses thorny shrubs and tree leaves at head height and
  above more than it grazes; `browse` reaches the neck out and up.
- Sleep: kneeling as in `kneel`, then the neck lowered and laid forward
  along the ground, the chin down.
- Dash: real camels do not leap. The dash is shown as a crouch on the
  hind legs and one long galloping bound forward.
- Calm near a player, never attacks: no `attack`. Looking down at a
  player is the game's head turn. The saddle and the second rider's
  seat are layers of the model stage, not animations.
- Ears, tail and the hump do not wobble: the hump is fat, firm in a
  well-fed animal. The tail hangs and swings late with the body's roll.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs, knees and hocks folding a little in the air; `body` rolls to the side of the planted pair; `neck` swings once a stride; `head` stays level; `tail`, ears late |
| `run` | hurrying, fleeing, ridden at speed | the pace: same-side pairs together, a short flight; `body` rolls; `neck` stretched forward; `tail` up a little |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `neck` and `head` drift slowly and nod |
| `ear_flick` | at random (gesture) | one ear back and out |
| `tail_swish` | at random (gesture) | `tail` to one side and back |
| `browse` | at shrubs, leaves | `neck` up and out; `head` pulls one mouthful; `jaw` grinds it once, sideways (the loop) |
| `graze` | at low shrubs, grass | `neck` turns down at the withers, `neck_upper` hangs on in the same line; `head` tears off one mouthful; `jaw` grinds it once, sideways (the loop) |
| `kneel` | told to sit, or resting awake | front legs kneel (`front_shin_*` fold back), then the hind legs fold under the rump, hocks behind; `body` sinks onto the chest; held: `jaw` chews (the loop); up: hind end first, then front |
| `sleep` | night | as `kneel` down, then `neck` and `head` laid forward on the ground; slow breathing (the loop); up as `kneel` |
| `dash` | ridden, the game's dash | `body` crouches on the hind legs, then one long bound: front legs reach, hind legs push; `neck` forward |

## Gait

- Walk: a lateral-sequence walk with the legs of one side close together
  (camels walk "near the pace"), up to about 1.5 blocks per second.
- Run: from about 2 blocks per second, the pace proper: both legs of one
  side in the air at once, a short flight between, up to 6 to 10 blocks
  per second; this is the camel's travelling speed. It gallops only in a
  short flight from danger; `dash` stands for that. The pace is not in
  the vocabulary as its own gait, and `trot` (diagonal) is a gait the
  camel hardly uses, so `run` is the pace.
- Uncertain: the walk's limb phase (fore after hind of the same side) is
  between about 0.08 and 0.2 in the studies and footage I know; 0.12
  below. Speeds are estimates.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.12 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.62 | 0.65 |

With the step: the body rolls towards the side whose legs are planted
(the camel's sway), the neck swings a little forward and back once
a stride, the head stays steady, and the tail swings late. The run
uses the tool's `PACE` table (same-side pairs at 0 and 0.5, duty 0.45):
a stride of 3.35 blocks in 0.488 s, 2 strides a second at the plan's
6.9 blocks/s (#253).

## Forms and coats

- Sexes: alike at a few blocks (the bull is larger and shows the pink
  `dulla` only in rut); no `female` form. Size alone is the game's scale.
- Old: no visible sign of age; no `old`.
- Season: a thicker, shaggier winter coat in cold deserts, shed in
  spring; small at this scale, not made now.
- Colour morphs: from near-white through sand and red-brown to dark
  brown in one herd: `pale` and `dark`, as the idea has them.
- Place: no clear difference by region; none.
- Juvenile: a full-sized young dromedary looks like an adult; none.
- Young: yes, `young`: a calf with very long thin legs, a short body, a
  woolly paler coat and only a small hump; it follows its mother.
