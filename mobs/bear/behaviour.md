# Bear: behaviour

## Summary

- A heavy, slow brown bear that ambles head-low, stops to sniff, and warns before it attacks.
- Standing is its rest pose with the ambients `breathe` and `sway`; the ear flick is a gesture.
- Reads from far by the shoulder hump above the rump, the low head with a short snout and thick straight legs.
- Ears, tail and the neck ruff only follow the body, late and small.
- Walk: a slow lateral four-beat walk, about 15 degrees of leg swing; run: a heavy gallop, head low.

## Behaviour

What the idea leaves open:

- The rear's "look around" is the game's: it turns the head; the rear
  itself only scents the air at the top.
- The chewing in `eat_ground` is head nods; no jaw part. The yawn on
  waking is the head raised high; no jaw either.
- No tail wag and no ear motion in the walk beyond a passive follow: the
  real animal barely moves either.
- Blinking is a texture swap (`bear_blink`).
- Rubbing: a brown bear stands up with its back to a tree and rubs it,
  side to side and up and down (general knowledge of rub trees, from
  memory).
- Climbing: brown bears climb less than black bears, but quickly and in
  bursts, hugging the trunk: at their ease the forelegs reach up in turn
  and the hind legs push; from danger they bound up it, both forelegs and
  then both hind legs (from memory). An earlier, slow climb was far too
  slow for the owner in play (2026-12-24).
- Coats: `coastal`, the brown bears of river mouths, salmon streams and
  shores (the Kodiak and the coastal brown bears; formerly the mob
  `coastal_bear`, folded into the bear by the owner, update 2). The same
  body, a step lighter and warmer on `bear_fur`, short sleek fur (fainter
  clumps, a sheen along the back, the ruff and fringes cut back to one
  row) and claws painted on the front paws. The real coastal bears are
  bigger; the game may scale the mob up a little for this coat.
  `dark`: chocolate brown, the legs near black (brown bears range from
  blond to near black), the same rule squeezed into `bear_fur`'s darker
  half.
- Forms: `old`, the main body with age in its texture: a grey muzzle
  (`eagle_white`), grey hairs round the eyes, three healed scars (a
  right cheek slash, two over the left shoulder) and a patchier coat.
- Fishing (`pounce`) and swimming (`swim`) come from the former
  `coastal_bear`, fitted to this bear's 10-texel legs and 25-texel body
  (its were 12 and 29): leg offsets 5/6 of its, the lunge 4 texels (its
  5). Most brown bears that reach salmon fish this way: they wait in the
  current, the head held out of the water, then plunge, both front paws
  pinning the fish, the head following to bite. The game draws the fish in
  its mouth; the bear carries it to the bank and eats it there with
  `eat_ground`. Swimming is a dog paddle with only the head
  and the top of the back above water.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod and slow swing; `ear_left`, `ear_right`, `tail`, `ruff`, fringes follow |
| `run` | chasing or fleeing | four legs; `body` heave; `head` low, rocking; ears back; `tail`, `ruff`, fringes stream |
| `breathe` | always (ambient) | `body` widens; `ruff` and fringes rock with it |
| `sway` | standing (ambient) | `head` drifts to each side and nods |
| `ear_flick` | at random (gesture) | one ear |
| `rear` | player close (warning) | `body` pitches up about the hind hips; hind legs stay planted; front legs hang; `head` sniffs at the top |
| `attack` | player stays | `body` half up and down hard and forward; `front_leg_right` swipes; hind legs planted; ears back |
| `eat_ground` | at food on the ground | front low, forepaws forward; `head` down, tearing and chewing |
| `rub` | at a tree trunk | up on the hind legs; `body` rubs side to side and up and down; forelegs and head follow |
| `climb` | on a tree trunk | `body` flat and low, turned to the bark by the game; legs splayed round the trunk reach and push in turn; `head` looks ahead |
| `scramble` | on a tree trunk, from danger | as `climb`, the forelegs together and then the hind legs |
| `swim` | in deep water (a gait played by time, about 1 m/s) | four legs paddle in walk order; `body` front a little up, a small roll; `head` up; `ruff` streams forward clear of the forelegs; fringes waver |
| `pounce` | standing in a stream with fish | `body` front a little low, `head` held high, watching with small turns (the loop); a leap forward, forelegs reaching; paws pin, `head` plunges and tugs; hind legs planted |
| `sleep` | resting | lies on the belly (all legs, `body`, `head`, planes); breathes slowly; gets up front first, stretches and yawns, shakes |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Running: a transverse gallop, the hind feet landing a
  tenth of a cycle apart, then the fore feet (from memory; bears also
  amble or pace in between, not made).
- Speeds: a real brown bear walks about 1 to 1.5 m/s (general knowledge,
  not measured). The game sets its own speeds. The gallop is a 0.305 s
  stride of 2.4 blocks (swing 30), so it matches the plan's 7.9 blocks per
  second at about 3.3 strides a second (#253).
- Climbing is played by time: `climb` in 0.56 s cycles, the walk's footfall
  order at a duty of 0.6, and `scramble` in 0.4 s bounds at a duty of 0.55.
  A gripping leg swings back 36 to 40 degrees from the shoulder or hip and
  slides a little along the body, its lowest edge on the ground the game
  lays on the bark, so its paw holds still there at 1.3 and 2 blocks per
  second, the plan's two climbing speeds (#253), and only at those.
- Swimming: a paddle at about 1 m/s, the legs in walk order, 1.5 s a
  cycle; played by time. At the plan's 0.86 blocks/s the paddling feet
  push back past the body as fast as the game moves it (#253).

| leg | walk touch-down (0-1) | walk duty | run touch-down | run duty |
|---|---|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 | 0.00 | 0.28 |
| `front_leg_left` | 0.25 | 0.65 | 0.45 | 0.28 |
| `hind_leg_right` | 0.50 | 0.65 | 0.10 | 0.28 |
| `front_leg_right` | 0.75 | 0.65 | 0.55 | 0.28 |

With the step: the body dips onto each front foot (the gait tool's bob),
the head nods after each front footfall and swings once per cycle, and
the tail and ears follow late and small.
