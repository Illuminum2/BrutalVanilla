# Capybara: behaviour

## Summary

- A calm, barrel-shaped grazer of the river bank that spends its day grazing, sitting on its haunches, lying in the shallows and swimming.
- Its own motions: `sit` (dog-like on the haunches, held) and `swim` low in the water with only eyes, ears and nostrils above.
- At a noise it freezes in `alert`, barks, and the group runs (`run`) for the water.
- Common tier: breathing, a slow head sway, ear flicks and a blinking texture.
- Walk: a slow lateral-sequence walk at about 1 block/s; a gallop from about 2.5 blocks/s when fleeing.

## Behaviour

- The hind legs are longer than the front legs: the rump stands higher than the shoulders, and the back slopes down to a short neck. The neck barely bends, so grazing tips the whole forebody and the front legs bend a little.
- No tail part: the real tail is a vestigial stub hidden in the fur.
- Sitting is on the haunches with the front legs straight, like a dog, not a sentry pose with forepaws at the chest (that is `lookout`).
- Sleeping is lying on the belly with the legs folded under, chin on the ground; in water the game plays the same pose with the body sunk.
- Swimming is a dog paddle with all four webbed feet; the body floats level and low, only the top of the head shows.
- The alarm is a short cough-like bark: the head jerks up with it.
- Ears flick often, most after surfacing.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| walk | moving slowly | four legs, body (roll), head (nod) |
| run | fleeing | four legs, body (pitch), head |
| swim | in water | four legs (paddle), body (small bob), head |
| breathe | always | body |
| sway | standing still | head |
| ear_flick | at random, every 4 to 12 s | ear_right or ear_left |
| graze | standing on grass | body (forward pitch), head, front legs |
| sit | resting, held | body, hind legs, front legs, head |
| sleep | at night or resting in shallows | body, four legs, head, ears |
| alert | at a noise or a nearby threat | head, ears, body |

## Gait

Walking speed: a lateral-sequence walk at about 0.8 to 1.2 blocks/s. Fleeing: a gallop, up to about 9 blocks/s for the real animal on a short burst. The switch is near 2.5 blocks/s. Whether a capybara trots in between is unclear from what I found, so no trot is planned.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| hind_leg_left | 0.00 | 0.68 |
| front_leg_left | 0.25 | 0.68 |
| hind_leg_right | 0.50 | 0.68 |
| front_leg_right | 0.75 | 0.68 |

With the step: a small head nod twice per cycle, a slight body roll towards the leg in stance, no tail.

Swimming: the dog paddle in diagonal pairs, 0.42 s a cycle, played by time. At the plan's 1.3 blocks/s the paddling feet push back past the body as fast as the game moves it (#253).

## Forms and coats

- Sexes: the male has a large dark, hairless scent gland (the morrillo) on top of the snout, visible at a few blocks; females are a little heavier. Main model is the male; `female` (no morrillo) is suggested.
- Old animals: no visible change. Not made.
- Season: no seasonal coat. Not made.
- Morphs: colour varies between individuals from reddish-brown to greyish or yellowish brown. The idea ties dark to shaded rivers and pale to open grassland; that is not documented, so both coats are described as variation within any group.
- Place: no clearly different-looking population. The lesser capybara (*Hydrochoerus isthmius*) is a species of its own, so a mob idea of its own, not a coat.
- Juvenile coat: none. Not made.
- Young: pups follow the group from the first day, with a large head, short body and fluffier fur. `young` is made.
