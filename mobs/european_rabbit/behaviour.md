# European rabbit: behaviour

## Summary

- A small brown rabbit that hops slowly while it feeds and dashes off in a zigzag when something comes near.
- Animations: slow hop and run, breathing, grazing, sleep, the upright lookout, a freeze with the hind-foot thump, and ear flicks and sniffs.
- Reads from far by the long upright ears, the big hind feet, the rounded back and the white scut flashed when it runs.
- It stands still most of the time, hunched over its feet with the nose working; it sits up tall on its haunches to look round.
- Walk: a slow hop, fore feet one after the other and both hind feet together, about 1 block/s; it bounds at up to about 10 blocks/s when it flees.

## Behaviour

What the idea leaves open, or where the real rabbit differs:

- Standing is the hunched rest pose with fast breathing (about two breaths
  a second); it holds still, so there is no `sway`. Turning the head and
  the ears onto a sound are the game's.
- The thump is made with **both** hind feet at once, not one: the rabbit
  freezes, ears up, then drums the hind feet on the ground once or twice.
- Grazing is nibbling with the head down, the jaw working fast, taking a
  hop forward now and then (the walk).
- The lookout is a sit on the haunches with the body upright and the
  forepaws hanging at the chest; the head turns in short jerks.
- Sleep: lying flat on the belly, the hind legs out to one side or tucked
  under, ears laid back along the back; slow breathing.
- Running, the tail is lifted so the white underside shows.
- Washing the face (`groom`) and the constant nose twitch: the nose is a
  texel or two, too small for a part; the twitch is the `sniff` gesture.
- Blinking is a texture swap (`european_rabbit_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly, feeding | four legs in a slow hop; `body` stretches and gathers; `head` level; `ear_right`, `ear_left` follow late |
| `run` | fleeing | four legs in a bound; `body` flexes; `ear_right`, `ear_left` laid back; `tail` up |
| `breathe` | always, while the body is free | `body` widens and narrows |
| `graze` | feeding | `head` down nibbling; `ear_right`, `ear_left` follow |
| `sleep` | night, resting | `body` down flat; legs tucked; `head` low; ears laid back |
| `lookout` | alert, no threat yet | `body` pitches up on the hind legs; front legs hang at the chest; `head` turns in jerks |
| `alert` | a threat nearby, before it runs | `body` freezes low; `head` up; ears up; `hind_leg_right`, `hind_leg_left` thump together |
| `ear_flick` | now and then | one ear flicks back and returns |
| `sniff` | now and then | `head` lifts and nods quickly |

## Gait

- Slow movement is a hop: the fore feet go down one after the other, then
  both hind feet swing past them and land together. Around 1 block/s,
  general knowledge, not measured. Above about 2 blocks/s it bounds (a
  half-bound with a long flight), up to about 10 blocks/s in a dash.
  The game makes the zigzag by turning the mob.
- I am unsure of exact duty factors; those below are estimates from
  footage descriptions, the hind feet staying down while the fore feet
  move.

The walk (hop):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.60 |
| `hind_leg_right` | 0.00 | 0.60 |
| `front_leg_left` | 0.45 | 0.55 |
| `front_leg_right` | 0.55 | 0.55 |

The run: both hind feet at 0.00, the left fore foot at 0.45, the right at
0.53, each down 12 % of the cycle: about 3 bounds a second at full speed.

With the step: the back arches as the hind feet come forward and flattens
as the fore feet reach; the head stays nearly level, the ears trail.

## Forms and coats

- Sexes: buck and doe look alike at a few blocks (the buck's head is a
  little broader). No form.
- Old age: does not show. No form.
- Season: the winter coat is a little thicker and greyer, not white. No
  coat.
- Morphs in the wild: near-black (melanistic) rabbits are common in some
  places; sandy and white-patched ones come from feral stock: `dark`,
  `spotted` and `gold`, all made.
- Place: no clear colour of a place; the idea's white `snow` coat and
  the grey-flecked `salt` are the vanilla rabbit's coats, kept for the
  rework.

## Contributor decisions

- A white `snow` coat for snowy places, as vanilla's rabbit has: the real
  European rabbit never turns white (the mountain hare does).
- Juvenile: no full-sized young coat. No coat.
- Young: kits leave the burrow at about three weeks and are met often,
  with a rounder body, a larger head and short ears: the form `young`.
