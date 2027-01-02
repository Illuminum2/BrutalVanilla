# Chicken: behaviour

## Summary

- The white farmyard hen, a rework of vanilla's chicken: it walks with its head bobbing, scratches and pecks for food, flaps its wings to slow a fall and sleeps with its head drawn in.
- Animations: walk, run, breathe, eat_ground (scratch and peck), fly (the flapping fall), sleep and lay_egg; take_off, land, preen and the rooster's crow come later.
- Reads from far by the round body tipped up at the back, the small head with a red comb and wattles, and the upright tail.
- The head stays still in the air while the body moves under it, then snaps forward: one bob per step.
- Walk: a two-legged walk, legs half a cycle apart, about 0.3-1 m/s; above about 1.3 m/s a short, grounded run with the wings held out.

## Behaviour

What the idea leaves open, and what the real bird does:

- The head holds still in space while a foot is planted and thrusts forward as the next one lands, so the bob is a forward snap, not an up-and-down nod.
- Eat: two or three backward scrapes with one foot, then the other, a step back and a few quick pecks at the scraped spot, the head up between pecks; repeated while it feeds (the loop).
- Run: the body flattens towards the horizontal, the neck reaches forward and the wings are held a little away from the body for balance; it runs a few metres and stops, not far.
- Fly: a chicken cannot fly far, but it beats its wings hard to slow a drop and to hop up a few blocks; vanilla shows only the flapping fall. Wings beat fast and wide, legs hang below, the body is tipped up.
- Lay egg: the hen settles onto her belly over the legs, the tail pumps two or three times with the body strained forward, she stands up and gives a short cackle with the head up (the egg song). The egg itself is the game's.
- Sleep: hens roost on a perch or the ground, sitting on the belly with the legs drawn in under the body, feathers fluffed, the head drawn back into the shoulders; on waking it stands, stretches one wing and leg and shakes.
- Standing: the rest pose with a quick breath; no sway, since a hen holds its head still and the game turns it to look.
- Blinking is a texture swap (`chicken_blink`).
- Comb and wattles are small, stiff and do not move by themselves.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` dips onto each planted foot; `head` holds, then snaps forward once per step; `tail` and folded wings follow late |
| `run` | fleeing, or hurrying | `leg_right`, `leg_left` faster and wider; `body` flatter; `head` forward; `wing_right`, `wing_left` held out from the body |
| `breathe` | always, quiet while a gait or an action claims the body | `body` width, about two breaths a second |
| `eat_ground` | feeding | `leg_right`, `leg_left` scrape backwards in turn; `body` tips forward; `neck` slides out of the body and `head` pecks in front of the feet, up between pecks (the loop) |
| `fly` | falling or hopping up | `wing_right`, `wing_left` beat fast and wide; `body` tipped up; legs hang; `tail` spreads |
| `sleep` | at night | `body` down onto the belly, legs drawn in; `head` drawn back into the shoulders; slow breathing (the loop); stands, stretches a wing and shakes |
| `lay_egg` | the game lays an egg | `body` down onto the belly; `tail` pumps; `body` strains forward; stands; `head` up for a short cackle |

## Gait

- A two-legged walk with the legs half a cycle apart. From about 1.3 m/s it turns into a grounded run: the same alternation, shorter contact and no flight phase, up to about 3-4 m/s in short bursts (general knowledge, not measured; the walk-run change in birds is gradual). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.65 |
| `leg_right` | 0.50 | 0.65 |

With the step the body dips onto each planted foot and rolls a little over it, the head holds and then snaps forward as the other foot lands, and the tail and folded wings follow late and small. In the run the duty factor drops to 0.34, so both feet are off the ground for a moment between steps, and the strides get longer and quicker: 42 degrees of leg swing, a 1.16 block stride three times a second, the plan's 3.4 blocks/s (#253). The body stays level and the head steady, as a running bird holds it.

## Forms and coats

- Sexes: the rooster has a much larger comb and wattles, long arched sickle feathers in the tail, hackles on the neck and stands taller. Made: form `male`.
- Old age: an old bird looks like a younger one at a few blocks. Not made.
- Season: hens moult in autumn and look ragged for a few weeks; a short, untidy phase, not worth a coat. Not made.
- Colour morphs: breeds come white, brown, black, speckled, buff and more; the idea takes brown (`dark`) and speckled grey and white (`spotted`). Made: `dark`; `spotted` left out (contributor's choice).
- Place: real chickens do not differ by place, their colour follows the breed; the idea's warm and cold land is the pack's choice of where each coat appears.
- Full-sized young: a pullet looks like a hen with a smaller comb. Not made.
- Young: the chick, a round ball of yellow down with a big head, short legs and no tail, follows its mother around the yard. Made: form `young`.
