# Horse: behaviour

## Summary

- The rework of vanilla's horse: a chestnut grassland grazer, wary of a player until tamed, then saddled, armoured and ridden as in vanilla.
- It reads by a long head on a high arched neck, a deep barrel on long slender legs, a flowing mane and a long full tail.
- Animations: `walk`, `trot`, `run`, `graze`, `rear`, `sleep` and the rider's `leap`; standing is the rest pose with `breathe` and `sway`, and `ear_flick` and `tail_swish` on top.
- Mane and tail stream in the trot and the gallop; the head nods in the walk and the gallop, and stays still in the trot.
- Walk: a four-beat lateral-sequence walk up to about 1.7 blocks per second, a diagonal trot up to about 4.5, a gallop up to about 14.

## Behaviour

Only what the idea leaves open, or the real animal does differently:

- Wild and feral horses live in bands of a stallion, a few mares and their foals; a tamed horse is alone or with the player's others. The game keeps vanilla's behaviour; the model only needs to look right alone.
- Wariness before taming is head up, ears forward, a snort and stepping away, not a fight; a horse kicks only when cornered or thrown into a buck. The kick is part of `rear` (it bucks and kicks out with the hind legs as it drops back) and needs no clip of its own.
- Grazing takes most of the day, the horse stepping on now and then with one foreleg forward; `graze` moves neck and head and lets `walk` carry the legs.
- A horse dozes standing with one hind hoof rested (its legs lock), and lies down only for short deep sleep, the legs folded under and the head low or flat. `sleep` is the lying pose, legs folded, as the contributor chose.
- Under a rider it jumps: it gathers on the hind legs, pushes off, tucks the forelegs and lands front first. That is vanilla's jump; the vocabulary's `leap` (crouch, push off, land) is that clip.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly, or grazing on the move | four legs, each with a lower leg at the knee or hock (`front_shin_*`, `hind_shin_*`); `body` bob; `neck` and `head` nod once a stride; `ear_left`, `ear_right` and `tail` follow late |
| `trot` | hurrying, or ridden at middle speed | diagonal leg pairs; `body` bounces; `head` steady; `tail` carried a little out |
| `run` | fleeing, or ridden at full speed | four legs in a gallop; `body` rocks once a stride; `neck` and `head` reach and stay steady; `tail` streams; ears back |
| `graze` | standing or walking on grass, at random | `neck` and `head` down to the grass; one pull (the loop); up again |
| `rear` | an untamed horse throws a rider | `body` pitches up on the hind legs, forelegs tucked; one strike with them (the loop); drops back and kicks out with both hind legs; `tail` swings |
| `leap` | the rider jumps | hind legs gather, `body` pitches up and forward, forelegs tuck; lands front first |
| `sleep` | night, resting | lies down front end first, forelegs folded under, hind legs along the flanks; the chin goes down to the ground; one slow breath (the loop); the head comes up, then up front end first |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 2.5 s |
| `sway` | always (ambient) | `head` drifts once to each side |
| `ear_flick` | at random, every 3 to 10 s | one ear flicks back and forward |
| `tail_swish` | at random, every 4 to 12 s | `tail` swishes out to one side and back |

## Gait

- Walk: a four-beat lateral-sequence walk, each hind foot landing a
  quarter cycle before the front foot of its side, up to about 1.7
  blocks per second (a real horse walks at about 6 km/h).
- Trot: a two-beat trot on diagonal pairs from about 2 up to about 4.5
  blocks per second, with a short float between the beats.
- Run: a transverse gallop (four beats, one hind and the front of the
  same side leading) from about 5 blocks per second up to about 14; the
  canter between trot and gallop is folded into `run`. Speeds are general
  knowledge, not measurements; the game sets its own.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the head and neck nod once a stride; the barrel rolls
slightly; ears and tail swing late, the mane is part of the neck. In the trot the head stays nearly still.

## Forms and coats

- **Sexes:** a stallion has a thicker, more crested neck, but at a few
  blocks mare and stallion look alike. No form.
- **Old:** an old horse greys around the eyes and gets a sway back, too
  small to show. No form.
- **Season:** the winter coat is longer and duller, not another colour.
  No coat.
- **Morphs:** yes, the main reason horses differ. Main coat chestnut
  (red-brown, mane the same or lighter). The idea's five: white, cream
  to palomino, bay (brown, black mane, tail and lower legs), dark brown
  to black, dapple grey; made as `white`, `pale`, `bay` (a new name), `dark` and `grey`, as the contributor chose.
- **Place:** horses are bred everywhere; colour does not follow place.
  No coat.
- **The young a player meets:** the foal, long-legged, short-bodied, a
  short brush of a mane and tail. Form `young`.
- **Markings:** vanilla's face and leg markings (blaze, socks) are an
  overlay layer of the game, not coats; not made here.
