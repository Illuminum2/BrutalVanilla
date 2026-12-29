# Green sea turtle: behaviour

## Summary

- A calm, low sea turtle that flies through warm water on long front flippers and hauls itself up sandy beaches to nest.
- Swimming is the main motion: slow, deep strokes of both front flippers together, the hind flippers steering.
- On land it heaves forward with all four flippers at once, then rests, its head nodding; it digs its nest with the hind flippers.
- Forms: `male` with the long tail, `young` as a dark hatchling with a big head and big flippers.
- Walk: all four flippers pull and push together, then reach forward; 0.23 blocks per 2 s heave (about 0.12 blocks per second), 0.6 swimming.

## Behaviour

What the idea leaves open, or the real animal does differently:

- It cannot pull its head or flippers into the shell (unlike pond
  turtles); they stay out, also asleep.
- `breathe`: the shell cannot swell. A turtle breathes by pumping its
  limbs and throat, so the head and front flippers draw in and out a
  little, one slow breath in 4 s; in water it lifts its head to the
  surface for it.
- `sway`: the head drifts a little to each side and lowers.
- It grazes seagrass and algae on the sea floor: the head dips and the
  serrated beak tears with a short pull back. No separate jaw part.
- Digging is two-phase on the real animal: the front flippers sweep out
  a body pit, then the hind flippers scoop the egg chamber, one after the
  other. `dig` keeps the hind-flipper scoops (the idea's), with a sweep of
  the front flippers to start.
- It sleeps on the sea floor or wedged under a ledge, head and flippers
  slack; on land the same pose.
- It cannot run: there is no faster gait on land than the haul, so no
  `run` (agreed with the contributor; `check` keeps the rig's warning).
- Blinking is a texture swap (`green_sea_turtle_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `swim` | in water | `front_leg_right`, `front_leg_left` beat together (down and back, twisting), `hind_leg_right`, `hind_leg_left` trail and steer; `body` bobs against the stroke; `head` steady |
| `walk` | moving on land | all four flippers planted 70 % of the heave, turning as the body passes them, then lift and reach forward; `head` nods with the heave |
| `breathe` | always (ambient) | `head` and `front_leg_*` draw in and out slightly, one breath in 4 s |
| `sway` | standing or holding still (ambient) | `head` drifts and lowers |
| `graze` | seagrass or algae in front | `head` dips, bites and tears back (the loop), up |
| `dig` | laying eggs on its home beach | front flippers sweep, then hind flippers scoop in turn (the loop), `body` tilts back; then sand pushed back over |
| `sleep` | night or tired | `body` settles flat, flippers slack, `head` down; slow breaths (the loop); head lifts, flippers stir |

## Gait

- Land: a symmetrical "butterfly" haul, typical of green sea turtles
  (loggerheads alternate instead): front pair together, hind pair
  together, nearly in phase, then a rest. In the game one heave in
  1.15 s, the flipper tips going back 0.19 blocks: the plan's 0.17
  blocks per second (#253).
- Water: front flippers beat together, about one stroke in 2 s cruising
  at about 0.6 blocks per second; bursts of 2 or more are short. The
  stroke makes lift, so no flipper pushes back past the body. As a first
  estimate (#253), one stroke carries the turtle 0.7 of its 1.47-block
  length: 0.61 s a stroke at the plan's 1.7 blocks per second, 1.6
  strokes a second.
- Duty factor on land is a rough estimate: the flippers stay planted
  through the rest.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `front_leg_left` | 0.00 | 0.70 |
| `front_leg_right` | 0.00 | 0.70 |
| `hind_leg_left` | 0.00 | 0.70 |
| `hind_leg_right` | 0.00 | 0.70 |

With the heave: the head nods down at the pull and up as the flippers
reach; no roll, both sides move alike. The body keeps its height: a
lift would raise the flat flippers off the sand.

## Forms and coats

- Sexes: the adult male's thick tail reaches well past the shell; the
  female's barely shows. Made: `male` (main model is the female, the one
  that nests).
- Old: no clear sign of age beyond barnacles and wear (a condition).
  Not made.
- Seasons: none. Not made.
- Morphs: shells run olive to brown with radiating streaks within one
  place; the game's texture covers this range. Not made.
- Place: the East Pacific "black turtle" (the same species) is near
  black. Not made (the contributor's choice).
- Juvenile at full size: none (the young grow into the adult's
  colours). Not made.
- Young: hatchlings are met on beaches: dark shell with pale rims, big
  head and flippers. Made: `young`.
