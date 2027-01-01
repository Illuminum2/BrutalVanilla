# Sabre-toothed tiger: behaviour

## Summary

- A heavy ambush cat of the cold plains: stalks low through cover, bursts out over a few blocks and wrestles big prey down before it bites.
- Signature tier: stalk, pounce, a grapple-and-bite attack with a very wide gape, a snarling warn that bares the sabres, a roar, eating over the kill and a cat's sleep.
- Reads from far by the bear-like forequarters, the back sloping down to low hindquarters, the bobbed tail and two long sabres below the chin.
- Walk: a lateral four-beat walk at about 1 block per second, head low; the run is a short rotary gallop at the plan's 7.6 blocks/s, 38 degrees of leg swing, that it gives up after a few seconds.

## Behaviour

What the idea leaves open:

- Built from the tiger's script, but heavier in front: the withers stand
  higher than the hips (the hind legs are shorter, the back slopes), and
  the forelegs are thick to the paw.
- The sabres are upper canines, part of the head: they never move with
  the `jaw`. The jaw drops below them; in `warn` and `attack` it opens
  far wider than any living cat's (about 110 degrees in the skull).
- `attack`: rears a little, both forelegs reach and pull down (the
  grapple), then the head stabs down and forward with the jaw wide; it
  does not swipe with one paw like the tiger.
- `pounce`: the leap at the end of the rush, short and heavy; the hind
  feet stay near the ground.
- `warn`: head low and forward, ears flat, jaw wide to show the sabres,
  a slow snarl; it comes before an attack on a player who comes close.
- `roar`: like the tiger's, head up more.
- Not a swimmer and not a climber; no `swim`, `rub` or `scratch` for now.
- Parts beyond the rig: `jaw`, `tail` (one short group), `ear_right`,
  `ear_left`.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` shoulder roll; `neck` and `head` low, small nod; `tail` bobs |
| `run` | chasing (short) | four legs in a gallop; `body` flexes; `head` low and steady |
| `stalk` | approaching prey | legs bent, body low; slow steps that freeze; `head` low and forward |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts and nods a little |
| `ear_flick` | at random (gesture) | one ear flicks back |
| `tail_swish` | at random (gesture) | the short `tail` flicks up and to one side |
| `pounce` | the end of a rush | crouch, hind legs push, forelegs reach forward and down; ears back |
| `attack` | the hit | forelegs grab and pull down; `head` stabs down with `jaw` wide; ears flat |
| `warn` | a player close | `head` low and forward, `jaw` wide, ears flat; `body` low and tense |
| `roar` | calling, warning | `head` up and forward, `jaw` wide; `body` heaves |
| `eat_ground` | eating a kill | lies down on its elbows, forepaws hold; `neck` and `head` tear, `jaw` works (the loop); gets up |
| `sleep` | resting | lies down on its belly, the chin on the forepaws; slow breathing (the loop); wakes, yawns with the `jaw`, gets up, stretches |

## Gait

- Walking speed: a lateral-sequence walk, like all cats, about 1 block
  per second (general knowledge of big cats, not measured; nobody has
  seen Smilodon walk). Above the walk it gallops, in short rushes only:
  its build is for power, not speed. The game sets its own speeds. The
  phases below are an estimate for a slow, heavy cat walk.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.68 |
| `front_leg_left` | 0.25 | 0.68 |
| `hind_leg_right` | 0.50 | 0.68 |
| `front_leg_right` | 0.75 | 0.68 |

With the step: the heavy shoulders roll with each front foot, the head
nods a little and stays low, the short tail bobs.

Gallop (`run`), a rotary gallop like the tiger's (no footage: Smilodon
is extinct). Heavier and shorter than a lion's: the legs swing 38
degrees and each foot is down for 0.24 of the stride, so the stride is
3.1 blocks and the clip travels the plan's 7.6 blocks/s at 2.4 strides
a second (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.24 |
| `hind_leg_right` | 0.09 | 0.24 |
| `front_leg_right` | 0.43 | 0.24 |
| `front_leg_left` | 0.54 | 0.24 |

## Forms and coats

- Sexes: S. fatalis shows little size difference between the sexes and
  no mane is known: no `female`.
- Age: an old animal with a broken sabre, a grey muzzle and scars reads
  at a few blocks: the form `old`.
- Season: on the cold steppe a thicker, greyer winter coat is likely
  (as in the lynx and the Amur tiger): the coat `winter`.
- Morphs: the colour is unknown; living cats of open land are plain,
  of woodland spotted: the coat `spotted`.
- Place: paler and thicker for snowy steppe: the coat `snow`.
- Juvenile: a full-sized young looks like an adult: none.
- Young: cubs (the milk sabres came in at about a year) with a round
  head, big paws and spots like most cat cubs: the form `young`.
