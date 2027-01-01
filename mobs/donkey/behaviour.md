# Donkey: behaviour

## Summary

- A calm, cautious grazer that stops and stands its ground instead of bolting, and brays loudly with the head stretched out.
- It reads from far by the big head, very long ears, short upright mane, tufted tail and grey-dun coat with a pale muzzle and belly.
- Animations: walk, run, graze, roar (the bray) and sleep; standing is the rest pose with `breathe` and `sway`, with `ear_flick` and `tail_swish` on top.
- The game turns the head and each ear on its own; ears and tail follow each step late, the mane does not move.
- Walk: a four-beat lateral-sequence walk up to about 1.2 blocks per second; it runs only when pushed, in a short gallop.

## Behaviour

What the idea leaves open, or the real animal does differently:

- Unlike a horse, a startled donkey freezes and weighs the danger instead of
  fleeing; it runs only when chased or hit, and not for long. The "plants
  its feet" refusal is that freeze: the rest pose with the head up, no
  animation of its own (the game stops it).
- Bray is the vocabulary's `roar` (neck stretched forward, jaw open, bellowing),
  not a new name: head and neck forward and a little up, jaw open, upper lip
  curled, ears back; the head pumps with each in-breath and out-breath
  ("hee-haw"), several times, then settles.
- Grazing needs no spread legs: the neck reaches the ground with the front
  legs straight. It may walk on slowly while grazing.
- Sleep: donkeys doze standing most of the time, but `sleep` is lying down on
  the chest, legs folded under, the head low or the chin on the ground. Like
  every equid it goes down front first and gets up **front end first**
  (forelegs out, then a heave of the hind end), unlike deer and cattle.
- The mane is short and stiff: part of the neck, it never swings.
- Saddle and chest are vanilla's layers for riding and carrying; this
  pipeline has no layers yet, so they come later (contributor's answer to note 1).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs, each with a lower leg at the knee or hock (`front_shin_*`, `hind_shin_*`); `body` bob; `neck` and `head` nod once a stride; `ear_left`, `ear_right` and `tail` follow late |
| `run` | chased or hit | four legs in a gallop; `body` rocks once a stride; `neck` and `head` reach and stay steady; `tail` streams; ears back |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 2.5 s |
| `sway` | always (ambient) | `head` drifts once to each side |
| `ear_flick` | at random, every 3 to 10 s | one ear swivels back and returns |
| `tail_swish` | at random, every 4 to 12 s | `tail` swishes out to one side and back |
| `graze` | on grass, at random | `neck` and `head` down to the grass; one pull (the loop); up again |
| `roar` | at random, more at dawn and when another donkey brays | `neck` and `head` forward and up; `jaw` open; ears back; the head pumps once with one hee-haw (the loop); settles |
| `sleep` | night, or resting | lies down front end first, forelegs folded under, hind legs along the flanks; the chin goes down to the ground; one slow breath (the loop); the head comes up, then up front end first |

## Gait

- Walk: lateral sequence, the hind foot landing a quarter cycle before the
  front foot of the same side, up to about 1.2 blocks per second (a real
  donkey walks about 1 to 1.4 m/s).
- Trot (planned, not made now): diagonal pairs, about 2 to 4 m/s.
- Run: a gallop from about 4 blocks per second, rarely kept up long. Speeds
  are general knowledge, not measurements; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the head and neck nod once a stride (a donkey
nods more than it rolls), the long ears bob late, the tail sways a little.

## Forms and coats

- Sexes: jack and jenny look alike at a few blocks; no form.
- Old: a greyer muzzle and eyes at most; no form.
- Season: a longer, shaggier winter coat; the coat `winter`, made (note 2).
- Morphs: grey-dun (main), dark brown to black (`dark`), light grey to white (`pale`), and spotted (pinto) donkeys exist; `dark`, `pale` and `spotted` are made (notes 1 and 2).
- Place: breeds differ (the shaggy Poitou), but no colour of a place; no coat.
- Juvenile: none; a grown young donkey looks like the adult.
- Young: the foal, often met with its mother: long legs, short body, big head, fluffy coat; the form `young`.

## Contributor decisions

- The dark cross cut to the mane, 3 texels of dark stripe on the back and a faint line to the tail, no shoulder stripe (note 4); concern: a real grey-dun donkey has the full cross, and the idea names it. Since the second polish round the dark texels behind the mane are gone too: the neck leaves its place on the back to graze, and the paint stayed behind; the faint line runs from the neck to the tail.
