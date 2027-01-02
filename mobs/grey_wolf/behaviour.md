# Grey wolf: behaviour

## Summary

- A pack hunter that trots for hours with the head level, gallops after prey, sits and watches, sleeps curled and howls with the head thrown back.
- Rework of vanilla's wolf: same silhouette and character, a model and texture of our own; base for the coyote and the dire wolf.
- Standing is `breathe` and `sway` with the `ear_flick` gesture; `sit`, `howl`, `shake`, `sleep`, `eat_ground` and `attack` are actions.
- Walk: a lateral four-beat walk below about 1.5 blocks/s, a diagonal trot (the wolf's travel gait) up to about 4, then a rotary gallop.

## Behaviour

What the idea leaves open:

- Head carried at or a little below the back line when trotting; the tail hangs low and relaxed, never curled over the back like a dog's.
- Sits the dog way: haunches down, hind legs folded beside the body, front legs straight, chest up. Sitting is held (a loop) until the game ends it.
- Howls standing or sitting: the head goes up and back to about 45 degrees, ears back, the jaw opening slowly; no separate jaw part (the head box tilts, the mouth is texture).
- Sleeps lying on its belly with the head on the forepaws, tilted, and the tail laid round beside it. A real wolf often curls nose to tail on its side; with rigid box parts that pose sinks parts through each other, so the model lies sphinx-like.
- Shake starts at the head and runs back to the tail, wet or after getting up.
- Bites in a lunge: head forward and down, front legs braced.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly | four legs; `body` slight roll; `head` small nod; `tail` swings |
| `trot` | travelling | legs in diagonal pairs; `body` level; `head` steady; `tail` low |
| `run` | chasing, fleeing | four legs in a rotary gallop; `body` flexes and pitches; `head` low, ears back; `tail` streams |
| `breathe` | always (ambient) | `body` swells and settles |
| `sway` | always (ambient) | `head` drifts, nods; `tail` drifts |
| `ear_flick` | at random (gesture) | one ear flicks back and up |
| `sit` | sitting (also the tame wolf's) | hind legs fold, `body` tilts up; held (loop), then up |
| `howl` | at night, in a pack | `neck` and `head` up and back, `ear_left`, `ear_right` back, `body` rises a little |
| `shake` | wet, after waking | `head` then `body` then `tail` twist in turn, ears flap |
| `sleep` | night | lies down through the sit, head onto the forepaws, tail round; slow breathing (loop); gets up front first, play-bow stretch |
| `eat_ground` | at a kill or food | `neck` slides out of the chest and down, `head` down tearing (loop) |
| `attack` | the bite | `neck` and `head` lunge forward and down, front legs brace, ears back |

## Gait

- Walk: lateral sequence, about 1 m/s. Trot: diagonal pairs, the long-distance gait, about 2-3 m/s. Gallop: rotary (the lead changes sides front to back), up to about 15 m/s in bursts. Speeds from general knowledge, not measured; the game sets its own.
- The trot's phases: each diagonal pair together, the pairs half a cycle apart, duty about 0.4 (a short float).
- The gallop's phases: left hind 0.00, right hind 0.10, right fore 0.45, left fore 0.55, each down 22 % of the cycle; a stride of about 3 blocks in 0.37 s, about 2.5 strides a second at the plan's 8.5 blocks/s (#253). The head rocks once a stride: the neck takes up the body's jolts.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the head nods a little at each front foot in the walk and stays level in the trot; the tail swings with the hips.

## Forms and coats

- Sexes: alike but for size (males about 20 % heavier); no form, the game scales.
- Old: grey muzzle, heavier neck, scars: `old`, made (the idea's).
- Season: thicker, greyer winter coat: `winter`, made.
- Morphs in one place: black wolves (North America): `black`, made.
- Place: white arctic wolves (`snow`), reddish-tawny wolves of warm dry land such as the Iberian and Arabian (`rusty`, new in the vocabulary): both made. The red wolf and the Ethiopian wolf are species of their own, not coats.
- Juvenile coat: none; a yearling looks like an adult.
- Young: pups with a short muzzle, round ears, big paws and a darker coat: `young`, made.
