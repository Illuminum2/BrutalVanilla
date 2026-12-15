# Common ostrich: behaviour

## Summary

- The largest bird: flightless, walks the savanna in small groups, pecks plants and seeds from the ground and outruns danger on its long two-toed legs.
- Reads from far by the long bare neck and small head, the round black body with white wing and tail plumes, and the thick bare thighs.
- First version: walk, run, breathe, graze, a forward kick (attack), a wing-spread threat (warn) and sleep sitting on its folded legs.
- It cannot fly: the rig's `fly` is a wild flapping of the spread wings while it falls.
- Walk: a two-beat bipedal walk at about 1 to 2 blocks/s; above about 3 blocks/s a run with a flight phase and 3 to 5 block strides, up to about 15 blocks/s.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The neck is two parts (`neck`, `neck_upper`), so it can bend low to the ground to peck, stretch forward in the run and lie flat in deep sleep; head and beak are one part.
- The leg is the thigh and drumstick (`leg_right`, `leg_left`, from the hip, the "knee" hidden in the body) and the long shank with the two toes (`foot_right`, `foot_left`, from the ankle, which bends backwards as in every bird).
- In the run the neck is held forward and low, and the wings half open for balance and for turning.
- The kick is forward and down, with the big toe's claw: the leg lifts high in front and strikes down. Ostriches only kick forward.
- The threat (`warn`): the wings spread and lift, the plumage puffs up, the neck comes low and sways, a hiss. The male's kneeling courtship dance is planned for later (`display`).
- It sleeps sitting on its folded legs, the shanks flat on the ground, the neck upright; in deep sleep the neck lies flat along the ground for a while. It does not bury its head in sand.
- Food is pecked plants, seeds and insects: `graze`, not `eat_ground` (note 1). `take_off` and `land` are left out: it cannot fly (note 1).
- Standing is the rest pose with `breathe` on top; a bird holds its head still, so no `sway`; looking around is the game turning the head.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | `leg_*`, `foot_*`; `body` rocks; `neck`, `neck_upper`, `head` bob a little; `tail`, wings follow |
| `run` | fleeing, chasing | `leg_*`, `foot_*` long strides; `body` level, bounces; neck forward and low; wings half open |
| `breathe` | always (quiet while a gait or `sleep` holds the body) | `body` widens; neck, legs, wings keep their size and place |
| `graze` | at random, standing | `neck`, `neck_upper` down to the ground, `head` pecks (the loop), looks up between pecks, up again |
| `attack` | hitting | `body` leans back; `leg_right` and `foot_right` lift high in front and strike down |
| `warn` | before an attack, threatened | `wing_*` spread and lift; `body` puffs; neck low, sways; `tail` up |
| `fly` | falling | `wing_*` flap wide and fast; legs dangle |
| `sleep` | at rest at night | legs fold, `body` down onto the shanks; neck upright, then flat on the ground (the loop, slow breaths); neck up, it stands, a shake |

## Gait

- Walking: a bipedal walk, left and right half a cycle apart, both feet down at each step change. Running: a bipedal run, each foot down well under half the cycle, with a flight phase between steps. The switch is near 3 blocks/s (general knowledge, not measured).
- Speeds: a walk about 1 to 2 blocks/s, a sustained run about 14 blocks/s, the top about 19 blocks/s. The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.60 |
| `leg_right` | 0.50 | 0.60 |

Run: same phases, duty factor about 0.30, about 2.2 cycles a second.

With the step: the body rocks a little over the planted foot; the neck bobs forward slightly; the tail plumes and wings follow late and small.

## Forms and coats

- Sexes: they look different at a distance (male black and white, female grey-brown): the form `female`, made.
- Old: an old ostrich looks like an adult: not made.
- Season: the breeding male's beak and shins turn pink to red: a small colour change, not made.
- Morph: no colour morphs in one place: not made.
- Place: subspecies differ in the neck's colour (pinkish in the north and east, blue-grey in the south): the main model has the pinkish neck and thighs, no place coat (note 1); the Somali ostrich with its blue neck is a species of its own.
- Juvenile: a one-year-old looks like a female: not made.
- Young: chicks walk with the adults from the first days, with a striped neck and spiky buff down: the form `young`, made.
