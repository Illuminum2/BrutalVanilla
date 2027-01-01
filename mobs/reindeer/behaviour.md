# Reindeer: behaviour

## Summary

- A herd deer of the cold north that walks and trots long distances, scrapes through snow with a front hoof to reach lichen, and flees together with the herd.
- It reads from far by its deep body on fairly short legs, the pale neck mane, the broad furred muzzle, large hooves and long sweeping antlers with a forward brow shovel; both sexes carry antlers.
- Animations: walk, trot, run (the escape gallop), graze, dig (the snow scrape before grazing) and sleep; standing is the rest pose with `breathe` and `sway`, and `ear_flick` and `tail_swish` on top.
- The game turns the head and the ears; ears and the short tail flick, the body breathes; head and ears follow each step late.
- Walk: a four-beat lateral-sequence walk up to about 1.3 blocks per second; it travels at a steady trot (about 3 blocks per second) and gallops when fleeing.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The main model is the adult bull in the summer and autumn coat: dark grey-brown with a pale neck and mane, a pale rump and belly and dark legs with a pale band above the hooves.
- Reindeer eat lichen, grass, sedges and in summer willow and birch leaves; they are not meat-eaters, so the idea's `eat_ground` is made as `graze`. Cratering, the hoof scrape through the snow, is `dig`: one front hoof paws the ground several times, nose down, then the muzzle goes into the hole.
- The trot is their travelling gait on migrations, faster and steadier than the walk; it is made as `trot`.
- Run is the flight of the herd: a gallop with the head forward, the tail up. The mod's AI decides when (a player near and not sneaking, a hit, a herd mate running).
- Sleep: down front end first onto folded forelegs, then the hind end, legs tucked under; asleep with the chin on the ground; gets up hind end first, then the forelegs.
- Antlers are bone and never move on their own. Blinking is a texture swap (`reindeer_blink`). The knee clicks of a walking reindeer are a sound, not an animation.

## Forms and coats

- Sexes: both carry antlers; the cow is smaller with smaller, thinner antlers and no mane. Made: `female`.
- Old: an old bull mainly has larger antlers, which the main model already carries at full size. Not made.
- Season: the winter coat is paler, thicker and longer on the neck. Made: `winter`.
- Morph: herded reindeer can be white or pied; wild ones are not. Not made unless wanted.
- Place: Svalbard reindeer are smaller and paler with short legs, woodland caribou darker; their bodies differ more than a coat can show. Not made.
- Juvenile coat at full size: none.
- Young: the calf is plain brown without spots, with a larger head, long legs and no antlers in its first weeks. Made: `young`.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly | four legs; `body` bob and slight roll; `neck` and `head` nod; `ear_left`, `ear_right`, `tail` follow |
| `trot` | travelling, hurrying | four legs in diagonal pairs; `body` bobs twice a cycle; `neck` and `head` nod a little |
| `run` | fleeing | four legs in a gallop; `body` stretches and gathers; `neck` and `head` low and forward; `tail` up; ears back |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 1.75 s |
| `sway` | always (ambient) | `head` drifts a little to each side |
| `ear_flick` | at random, every 3 to 10 s | one ear flicks back |
| `tail_swish` | at random, every 4 to 12 s | `tail` flicks to one side |
| `graze` | standing or walking on grass or snow, at random | `neck` and `head` down; one pull of the head (the loop); up again |
| `dig` | on snow, before grazing | `neck` and `head` down; `front_leg_right` paws the ground back once (the loop); muzzle into the hole; back to rest |
| `sleep` | night, or resting | down onto the folded forelegs, then the hind end; the chin on the ground; one slow breath (the loop); head up, hind end up first, then the forelegs |

## Gait

- Walk: lateral sequence, the hind foot landing about a quarter cycle before the front foot of the same side, up to about 1.3 blocks per second (real walk about 1 to 1.5 m/s).
- Trot: diagonal pairs, about 2 to 4 blocks per second; the caribou's sustained travelling gait.
- Run: a transverse gallop at the plan's 9.1 blocks per second, with a moment off the ground. Speeds are general knowledge and estimates, not measurements; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the neck and head nod after each front footfall, the body rolls slightly, the ears bounce late and the tail sways a little.

Gallop (`run`), a transverse gallop as galloping reindeer use: the fore
feet land in the same order as the hind ones, left then right. Each foot
is down 22 % of the stride and the legs swing 33 degrees each way, so the
stride is 4.4 blocks and the clip travels the plan's 9.1 blocks/s at 2.05
strides a second (#253). Knees and hocks bend while a foot is in the air, and
the neck turns against the body, so the head stays level:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.22 |
| `hind_leg_right` | 0.10 | 0.22 |
| `front_leg_left` | 0.40 | 0.22 |
| `front_leg_right` | 0.50 | 0.22 |
