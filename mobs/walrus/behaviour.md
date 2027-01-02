# Walrus: behaviour

## Summary

- A huge, heavy, nearly hairless walrus bull that lies hauled out on shores and ice, swims well and feeds on clams from the seabed.
- Reads from far by the two long white tusks, the bristly whisker pad, the bumpy neck and the wrinkled cinnamon-brown skin.
- Animations: walk, run, swim, eat_ground, sleep, warn, attack, and its own haul_out, scratch and roar, the ambients breathe and sway, and the gesture sniff.
- On land it is slow and clumsy: it heaves its weight forward on the fore flippers, with the hind flippers turned forward under the body.
- Walk: a slow lateral-sequence walk on all four flippers, about 0.5 blocks per second; hurrying, a lurching half-bound of about 1.5.

## Behaviour

What the idea leaves open, or the real animal does differently:

- At rest it lies on its belly, propped on the fore flippers with the head up; it does not stand clear of the ground like a land animal. The belly stays close to the ground in the walk too.
- It walks on all four flippers, with the hind flippers turned forward under the body (Wikipedia: it "can turn its rear flippers forward and move on all fours").
- It swims with side-to-side sweeps of the hind flippers and the rear body. The fore flippers lie against the sides and steer.
- It feeds by rooting: the snout and whiskers sweep the bottom, water jets clear the mud, and it sucks the clam out. `eat_ground` shows the rooting; the game draws no food.
- Threatening, it raises the head and chest and shows the tusks; the strike is a downward stab of the tusks. Bulls with the largest tusks dominate.
- Hauling onto ice, it hooks its tusks into the ice and pulls itself up (`haul_out`, a new name). Hauled out, it often stops to scratch with a fore flipper (`scratch`, a new name). Bulls bellow with the head raised (`roar`); the mouth opens a little under the whisker pad, so the head gets a small `jaw`.
- It sleeps on its belly or side on land; the model sleeps on its belly, because a roll onto the side pushes the box legs through the body. Floating upright on the throat air sac is the water sleep, which is not made now.
- Blinking is a texture swap (`walrus_blink`). The game turns the head itself.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on land | four flippers in lateral sequence; `body` rolls and heaves; `body_rear` yaws a little at the waist; `head` nods after each fore flipper |
| `run` | fleeing to the water, or charging | fore flippers in turn, hind flippers together; `body` arches and heaves; `head` bobs |
| `swim` | in water | `body_rear` and hind flippers sweep side to side; hind flippers point back; fore flippers tucked, steering; `head` level |
| `breathe` | always (ambient) | `body` widens 2 %, one breath in about 3 s |
| `sway` | always (ambient) | `head` drifts 3 degrees each way and dips 1 |
| `sniff` | gesture, every 8 to 25 s | `head` lifts 6 degrees once, whiskers working |
| `eat_ground` | feeding | `body` leans forward; `head` down, snout sweeping to one side and the other (the loop) |
| `sleep` | tired | way in: sinks onto the belly, flippers flat beside it; loop: a slow heavy breath; way out: head lifts, heaves up on the fore flippers |
| `warn` | threatened | `body` rises on the fore flippers; `head` raised and tilted back to show the tusks, a short shake |
| `attack` | hitting | `head` up, then stabbed down with the tusks; `body` lunges after it |
| `haul_out` | leaving water onto a ledge or ice | `head` reaches up and hooks the tusks down over the edge; fore flippers scrabble; `body` and `body_rear` heave up after it, hind flippers push |
| `scratch` | hauled out, undisturbed | `body` rolls a little onto one side; one fore flipper scratches neck or flank, a stroke at a time (the loop); `head` tilts into it |
| `roar` | a bull near rivals or a threat | `head` raised, `jaw` opens a little; `body` swells at the throat; a short shake at the end |

Parts beyond the rig: `neck` (between `body` and `head`, sharing every lift and nod), `tusk_tip_right`/`tusk_tip_left`, `body_rear` (the hindquarters, pivot at the waist), `hind_flipper_right`/`hind_flipper_left` (pivot at the ankle, turning forward for land and back for swimming) and `jaw` (the small lower jaw under the whisker pad, visible at rest).

## Gait

- Walking: a lateral-sequence walk, with each hind flipper followed by the fore flipper of the same side. Hurrying: a lurching half-bound (note 10): the hind flippers push together, the chest is thrown forward and both fore flippers land nearly together, the body arching and heaving unevenly. Walk about 0.5 blocks/s; the lurch starts at about 1 and tops out near 1.5. In the game the lurch swings the flippers 12.5 degrees each way, a stride of about 0.7 blocks in 0.55 s, the plan's 1.3 blocks/s (#253). These speeds are estimates: Wikipedia gives no land speed.
- Swimming: the sweep makes thrust like a fin, so no flipper pushes back past the body. As a first estimate (#253), one full sweep carries the walrus 0.7 of its 2.94-block length: 0.33 s a sweep at the plan's 6.2 blocks/s, 3 sweeps a second.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.75 |
| `front_leg_left` | 0.25 | 0.75 |
| `hind_leg_right` | 0.50 | 0.75 |
| `front_leg_right` | 0.75 | 0.75 |

With the step: the heavy body rolls over the planted side and heaves up a little at each fore flipper's push. The head nods after it, and the hindquarters swing slightly at the waist.

## Forms and coats

- Sexes: both have tusks, but the cow's are shorter and thinner and she lacks the bull's neck bosses. She also weighs about two thirds of the bull. Form `female`: made.
- Old: old bulls get paler, almost pink, with longer scarred tusks. A bull already carries most of this: not made, unless the contributor wants it.
- Season: a summer moult of the sparse hair, too small to see. Not made.
- Morphs: none.
- Place: Atlantic walruses have shorter tusks and a flatter snout, a body difference and not a colour. Not made.
- Juvenile: the young look like small adults once grown. Not made.
- Young: calves stay with the cow for two years or more and are dark brown, without tusks, with a short snout. Form `young`: made.
- Pale after cold water and pink when warm is a condition, so not now.
