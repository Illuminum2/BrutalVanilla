# Domestic pig: behaviour

## Summary

- A calm, round pink farm pig that roots along the ground, trots off in short bursts with its ears flapping and flops onto its side to sleep.
- A rework of the vanilla pig: the same low box body, short legs and flat snout read at once, with our own model, texture and layered animations.
- Standing is the ambients `breathe` and `sway` with the gestures `sniff`, `ear_flick` and `tail_swish`; rooting is `graze`.
- Reads from far by the long barrel on short legs, the flat disc of the snout, the forward-tipped ears and the curled tail.
- Walk: a lateral four-beat walk with short steps; it trots when hurrying and breaks into a short gallop only in panic.

## Behaviour

What the idea leaves open:

- The real pig is not shy of people: it walks up, sniffs with the snout
  raised and goes back to rooting. The game does the following; the clip
  is the gesture `sniff`.
- Rooting: the snout goes into the soil and pushes forward and up in
  short shoves, the head turning a little between them; it chews with
  small nods. Front legs stay planted.
- The thin curled tail flicks against flies and straightens a little in
  the trot and the gallop (excitement, alarm).
- The ears stand up and tip forward, as on a Large White (the
  contributor's choice); in the trot they flap with each step (they
  follow late, they do not move by themselves).
- Sleep: down on the knees, rump after, then it rolls onto its side with
  the legs stretched out; a pig sleeps on its side far more than a wild
  boar shows. Up: front legs first (sitting like a dog), then the rump,
  and a shake.
- No tusks on the main model; no jaw part. Blinking is a texture swap
  (`domestic_pig_blink`).
- Riding: the vanilla saddle must still fit. It is a layer of its own
  over the body; the body box keeps a plain top for it.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | hurrying (following food, the short bursts) | diagonal pairs; `body` bounce; ears flap; `tail` lifts |
| `run` | panic after a hit | short gallop; `body` pitches; ears back; `tail` straight |
| `breathe` | always (ambient) | `body` widens and settles |
| `sway` | always (ambient) | `head` drifts to each side and nods |
| `sniff` | now and then, near a player (gesture) | `head`: the snout lifts, quick small nods |
| `ear_flick` | now and then (gesture) | one ear back and out, `ear_flick_right`, `ear_flick_left` |
| `tail_swish` | now and then (gesture) | `tail` flicks to each side |
| `graze` | foraging | `head` down, snout shoves forward (the loop); `body` rocks with each shove |
| `sleep` | night | front legs fold, then hind legs; `body` rolls onto its side; asleep: breathing, an ear flick; up front first, then a shake |

## Gait

- Walk: lateral-sequence walk (hind foot, then the fore foot of the same
  side), duty factor about 0.65. Trot from about 1.2 m/s on diagonals,
  gallop above about 3 m/s and only for a few strides. Speeds are
  general knowledge for farm pigs, not measured; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

Trot: `hind_leg_left` with `front_leg_right` at 0.00, the other pair at
0.50, duty factor about 0.45. The gallop follows the wild boar's.

With the step: the body dips on each front foot, the head nods after it,
the ears bounce late and the tail swings a little.

## Forms and coats

- Sexes: the boar has heavier shoulders and short tusks showing: the form `male` (the main model is the sow).
- Old age: an old sow is larger with a sagging belly; size alone, the game scales: not made.
- Season: a pink pig does not change its coat: no season coat (the woolly breed's thick winter coat is the `highland` coat).
- Colour morphs: yes, many breeds: `dark` (near-black) and `spotted` (pink with dark patches). A ginger coat would need a new name; not made for now.
- Place: the woolly, curly coat of cold places: `highland`.
- Full-sized young: no different coat: no `juvenile`.
- Young: piglets are met everywhere: the form `young`, a big head on a short body and short legs; plain pink, not striped (only the woolly breed's piglets are striped).
