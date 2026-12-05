# Goblin: behaviour

## Summary

- A small, hunched, wiry goblin with long arms and big ears that skulks alone and charges in packs, swinging a club.
- First version: walk, idle (hunched, looking around), attack (an overhead club swing) and run; the black variant uses the same model.
- Reads from far by the big head with large pointed ears, the forward hunch and arms that hang to the knees.
- Ears follow the head late and small; the club is held in the right hand and moves only with `arm_right`, except while it eats or sleeps: then it lies on the ground.
- It eats hunched over food in both hands, sleeps curled up on its left side, warns by shaking the club and hopping, and stalks low and slow when alone.
- Walk: a crouched bent-knee biped walk with about 25 degrees of leg swing, a run of about 40 degrees with a deeper lean.

## Look

Inspired by the Gothic goblins, our own design:

- Thin, wiry arms and legs, a small pot belly, a bald head too big for
  the body with large ears sweeping out and back.
- Big yellow eyes under a heavy brow, a wide mouth with a few teeth.
- A brown leather loincloth (a thin box on `body`) and a rough wooden
  club, thicker at the end.
- Skin a dull olive green-grey, lighter on the belly; the black variant
  near-black grey with the same eyes.

## Behaviour

What the idea leaves open:

- The club is a part of its own (`club`) inside `arm_right`, pivoting at
  the hand; it is part of the model, not a held item, so it shows in
  every animation.
- The hunch is the rest pose: the body leans forward about 20 degrees,
  the head sits forward of the shoulders and is raised against the lean.
- To have both hands free the goblin lays the club down: in `eat_held`,
  and from `fall_asleep` through `sleep` until `wake_up`. It lies at the
  same spot in all of them.
- Keeping its distance while alone uses `walk` backwards; no separate
  animation. Fleeing uses `run`.
- Blinking is a texture swap (`goblin_blink`); the same texture keeps the eyes closed while it sleeps.
- No tail.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | `leg_left`, `leg_right`; arms swing opposite the legs; `body` bob and sway; `head` nod; `ear_left`, `ear_right` follow |
| `idle` | standing | `body` breathing; `head` turns to look around, now and then a quick double look; one ear twitch |
| `attack` | player in reach | `arm_right` raises the `club` overhead and swings it down; `body` and `head` lean into it; `arm_left` pulls back |
| `run` | charging or fleeing | as `walk`, wider and faster; `body` leans further forward; arms pump bent |
| `eat_held` | food | `body` bends down and `arm_right` lays the `club` on the ground; both arms forward, hands together under the mouth; `head` gnaws in two bouts |
| `fall_asleep` | night in the village | bends down, club on the ground, sits down on its backside, turns and rolls over onto its left side, legs drawn up |
| `sleep` | asleep | `body` breathes every 3 s, `head` and `arm_right` follow, one twitch of `ear_right` |
| `wake_up` | morning | sits up, both arms stretch, `arm_left` scratches `ear_left`; leans over its feet, gets up with the club |
| `warn` | the pack is about to charge | `arm_right` shakes the `club` overhead; three hops, 2 texels high, the `body` dipping before and after each; `ear_right`, `ear_left` laid back |
| `stalk` | alone, near the player | as `walk`, short and slow; `body` leans 15 degrees further, `head` stays up |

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
after each footfall and the ears flap after it. The run: stride 1.22 blocks
per 0.6 s cycle, so the game plays 0.49 s of `run` per block.

The stalk: each foot down 70 % of the cycle, stride 0.41 blocks per 1.6 s
cycle, so the mob moves at 0.26 blocks per second while it plays.
