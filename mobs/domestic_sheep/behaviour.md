# Domestic sheep: behaviour

## Summary

- A rework of the vanilla sheep: a square woolly body on thin pale legs, a narrow hornless face and ears held out sideways; the wool is a layer of its own that is shorn and dyed as in vanilla.
- First version: walk, run, breathing and sway, ear flicks and tail swishes, graze, sleep, and its own `alert`: head up, ears forward, a stamp of a forefoot.
- The flock bunches and runs together; one alarmed sheep sets the others off (the game's AI, played with `alert` and `run`).
- The ewe is the main model; the ram (curled horns, heavier neck) and the lamb (long legs, short wool) are forms, and a black-faced, black-legged coat is offered.
- Walk: a lateral four-beat walk in small quick steps, about 1 m/s; a trot about 2.5 m/s; a gallop when fleeing, up to about 10 m/s.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The idea's "eat_ground" is `graze`, the vocabulary's name for a plant
  eater: the head goes down, the split lip crops close to the ground
  (Wikipedia), short pulls and chewing nods.
- The idea's "idle" is `breathe` and `sway` with the gestures `ear_flick`
  and `tail_swish`; blinking is a texture swap.
- A sheep that hears a threat freezes, head high and ears forward, and
  stamps a forefoot; cornered it stamps again (Wikipedia: "stamp"). That
  is `alert`, its own motion.
- It lies on its folded legs, chest down, forelegs first down and hind
  end first up as cattle do; asleep the head rests low or turned back
  along the flank (not sourced). It chews the cud lying down.
- The wool is a layer of boxes of its own over a shorn body: body, top
  of the neck and head, upper legs. It moves with the part it covers and
  is painted in neutral light greys, so the game's dye tint gives clean
  colours. Shorn, the thin body and legs show.
- A short tail hangs down, the length of a docked one (Wikipedia: tails
  "hang down, even when short or docked").

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob; `head` nod; `tail` after it |
| `run` | fleeing, the flock bunching | four legs in a gallop; `body` heave; `head` forward; `ear_right`, `ear_left` back |
| `breathe` | standing | `body` swells and settles, the wool with it |
| `sway` | standing | `head` drifts and nods |
| `ear_flick` | at random | one `ear_*` back and forward |
| `tail_swish` | at random, more while grazing | `tail` to one side and back |
| `graze` | standing on grass, at random; when it eats grass as vanilla's | `head` down to the ground, cropping pulls, chewing nods, up again |
| `sleep` | night, resting | legs fold, `body` down onto the chest, `head` low then turned back; slow breathing; up hind end first, a shake |
| `alert` | a player or a mob running close, a flock mate alarmed | `head` up, both ears forward, `front_leg_right` stamps once or twice, then relaxes |

## Gait

- Walking speed: a lateral-sequence walk, about 1 m/s, short quick
  steps. Hurrying: a diagonal trot, about 2.5 m/s (planned). Fleeing: a
  gallop, up to about 10 m/s. Speeds not sourced (the Wikipedia page
  gives none).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

Gallop (`run`), unsure of the exact phases (no footage measured); the
short duty and a 34 degree swing give a 2.07 block stride, so the clip
travels the plan's 6.9 blocks/s at 3.3 strides a second (#253):

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.28 |
| `hind_leg_right` | 0.10 | 0.28 |
| `front_leg_left` | 0.45 | 0.28 |
| `front_leg_right` | 0.55 | 0.28 |

With the step: the head nods a little with each forefoot, the body bobs
twice per stride, the tail swings late and small.

## Forms and coats

Checked against en.wikipedia.org "Sheep" (read 2026-12-10); "not
sourced" marks general knowledge.

- **Sexes:** breeds are polled in both sexes, horned in both, or horned
  in rams only; rams are "50 to 60 percent heavier" (Wikipedia). The ewe,
  hornless, is the main model; the ram with lateral spiral horns and a
  heavier neck is the form `male`, from the idea.
- **Old:** nothing on the page; an old ewe looks like an adult. Not made.
- **Season:** wool breeds grow wool all year and do not moult
  (Wikipedia); the shorn state is the game's. Not sourced: shorn in
  spring, a flock goes into winter with most of a year's fleece, at its
  thickest just before the shearing. Made at the owner's request
  (2026-12-11, with a reference picture for the look): the coat `winter`,
  a fleece hanging almost to the ground and wool round the head, in
  every form.
- **Morphs:** colours "range from pure white to dark chocolate brown,
  and even spotted or piebald"; dark-faced breeds (Suffolk, Downs) are
  common. The wool colour is the game's dye tint, so the coat `dark` is
  a black face, ears and legs with light wool (the contributor's choice,
  2026-12-10), not dark wool.
- **Place:** breeds differ, but not by place in a way a player sees. Not
  made.
- **Juvenile:** a full-sized young sheep looks like an adult. Not made.
- **Young:** lambs stand within an hour and follow the ewe (Wikipedia).
  Not sourced: longer legs, a larger head, short tight wool. The form
  `young`, from the idea.
