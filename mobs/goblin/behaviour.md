# Goblin: behaviour

## Summary

- A small, hunched, wiry goblin with long arms and big ears that skulks alone and charges in packs, swinging a club.
- Standing is its hunched rest pose with the ambients `breathe` and a small `sway` of the head, and the gesture `ear_flick`; it attacks with an overhead club swing; the black coat is a texture on the same model.
- Reads from far by the big head with large pointed ears, the forward hunch and arms that hang to the knees.
- Ears follow the head late and small; the club is held in the right hand and moves only with `arm_right`, except while it eats or sleeps: then it lies on the ground.
- It eats hunched over food in both hands, sleeps curled up on its left side (one `sleep`: settling, asleep, getting up), warns by shaking the club and hopping, and stalks low and slow when alone.
- Walk: a crouched bent-knee biped walk with about 25 degrees of leg swing, a run of about 40 degrees with a deeper lean.

## Look

Inspired by the Gothic goblins, our own design:

- Thin, wiry arms and legs, a small pot belly, a bald head too big for
  the body with large pointed ears sweeping out and back.
- Big yellow eyes under a heavy brow, a wide mouth with a few teeth.
- A brown leather belt and loincloth (a thin box on `body`) and a rough wooden
  club, thicker at the end.
- Skin a dull olive green-grey, lighter on the belly; the black coat
  near-black grey with the same eyes.

## Behaviour

What the idea leaves open:

- The club is a part of its own (`club`) inside `arm_right`, pivoting at
  the hand; it is part of the model, not a held item, so it shows in
  every animation.
- The hunch is the rest pose: the body leans forward about 20 degrees,
  the head sits forward of the shoulders and is raised against the lean.
- To have both hands free the goblin lays the club down: in `eat_held`,
  and in `sleep` from settling down until it gets up. It lies at the
  same spot in both.
- Its legs hang from the root, not from the body, so the gaits claim the
  `body` in the card's `[play]`: the body's bob, sway and lean are part of
  each gait, and an action that bends the body (eating with the club on
  the ground) stops the goblin instead of playing over its steps.
- Keeping its distance while alone uses `walk` backwards; no separate
  animation. Fleeing uses `run`.
- Blinking is a texture swap (`goblin_blink`); the same texture keeps the eyes closed while it sleeps.
- No tail.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | `leg_left`, `leg_right`; arms swing opposite the legs; `body` bob and sway; `head` nod; `ear_left`, `ear_right` follow |
| `run` | charging or fleeing | as `walk`, wider and faster; `body` leans further forward; `head` held level over its bob; ears laid back |
| `stalk` | alone, near the player | as `walk`, short and slow; `body` leans 15 degrees further, `head` stays up |
| `breathe` | always (ambient) | `body` widens 0 to 2.5 % and deepens half as much, one breath in 1.75 s; `loincloth` swells with it; `head` and arms keep their size and place |
| `sway` | always (ambient) | `head` drifts 4 degrees to each side over 6 s and nods 1.5 over 3 s |
| `ear_flick` | now and then (gesture, every 3 to 10 s) | one ear, `ear_right` or `ear_left`, flicks 20 degrees back and returns in 0.4 s |
| `attack` | player in reach | `arm_right` raises the `club` overhead and swings it down; `body` and `head` lean into it; `arm_left` pulls back; the hit lands at 0.47 s |
| `eat_held` | food | `body` bends down and `arm_right` lays the `club` on the ground; both arms forward, hands together under the mouth; `head` gnaws in two bouts, the head turning side to side in the first and looking up between them (the loop section: both bouts and the look up); claims `head` |
| `sleep` | night in the village | way in: bends down, club on the ground, sits down on its backside, turns and rolls over onto its left side, legs drawn up; asleep (the loop section): `body` breathes every 3 s, `head` and `arm_right` follow, one twitch of `ear_right`; way out: sits up, leans over its feet and gets up with the club (the hurry stretch), stretches both arms and `arm_left` scratches `ear_left` standing; claims every part |
| `warn` | the pack is about to charge | `arm_right` shakes the `club` overhead; hops 2 texels high, the `body` dipping before and after each (the loop section: five hops); `ear_right`, `ear_left` laid back, claimed |

The game turns the head to look and the ears onto sounds itself; no clip
looks round.

## Gait

- Walking speed: a two-beat biped walk on bent knees, always one foot on
  the ground. Running: a run with a short flight phase (duty factor below
  0.5). Being a made-up creature, there are no measured speeds; the game
  sets its own, about a zombie's when walking and faster when charging.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.60 |
| `leg_right` | 0.50 | 0.60 |

With the step: the body dips onto each footfall and sways a little to the
standing leg, the arms swing opposite the legs and late, the head nods
after each footfall and the ears flap after it (in the run the head stays
level). The run: each foot down
30 % of the cycle and a 48 degree swing give a 2.0 block stride per 0.34 s
cycle, so the clip travels the plan's 5.8 blocks/s at 2.9 strides a second
(#253).

The stalk is played by time, not by distance: each foot down 70 % of the
cycle, stride 0.414 blocks per 1.6 s cycle, so its feet match the ground
when the goblin moves at 0.26 blocks per second (3.9 s of `stalk` per
block).
