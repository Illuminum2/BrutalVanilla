# Feedback: green_sea_turtle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 0, texture 0, animated 0, forms 0

## What worked well

- `claim` doing the branch, card, draft pull request and issue label in one go, and printing the next step.
- `--questions-file` for the concept's open points (run, forms, coats): answered in one round.
- `measure --animation walk` printing per-leg slide, sink and touchdown: it was the only way to see the hand-keyed flipper walk was right, and it exposed the corner tie-break below.
- `build --compare` after the flippers got longer inside the belly: it confirmed the texture of every visible cube stayed.
- Building the forms from one `BODIES` table, with the flipper reach kept equal, made the walk fit all three models with no extra keys.

## What did not work

- The quadruped rig wants `run`, which a sea turtle does not have; the warning stays in `check` for good. A rig or per-mob way to say "no run" would keep the output clean.
- `gait.walk` cannot key flat flippers, so the walk was hand-solved ([problem file](green_sea_turtle-flat-flippers-walk.md)). Slides ended at 0.5 and 0.8 texel, above the 0.3 aim.
- `refs --add` hit Commons' rate limit (HTTP 429) after five downloads in a row; the message asks "is this machine offline?", which is misleading. Retrying later worked.
- The `shell up 8 colours` warning counts texels hidden under the head; there is no way to tell `check` they are never seen.

## Tips and tricks

- For a flat limb, droop it 1.5 degrees tip down and lift its pivot to match, so one corner is clearly lowest; then the contact `measure` follows is the same on both sides.
- Let a flat flipper reach 3 to 4 texels into the belly: it can then slide in its socket while the yaw changes, and `joints` shows no gap.
- A turtle's `breathe` without scale (head 0.2 texel in and out) passes `check` and suits an animal whose shell cannot swell.
- Keep forms' limb lengths equal and move only their pivots: formula-keyed animations then fit every form.

## Problems found

- `refs` 429 message, above.
- `measure --model` takes a bare file name (`green_sea_turtle_young.bbmodel`), not a path; the error "is not a model file name" does not say so.
- #253 (PR #405): the haul was 1.8 times too slow for its plan. A longer flipper stroke made the stance slide grow with it (hind 1.30 -> 1.64 texels), so only the cycle changed: 2.0 -> 1.15 s at the same 0.19 block stride, 0.17 blocks/s. Slide and sink stay at main's level, which is already above the aims (front sink 0.32, hind slide 1.30 texels): the drooped flipper tips press in and the tip line does not follow the ground. Not seen in game.
- #253 swim (fin method trial): the clip length comes from 0.7 body lengths a beat, an estimate, not a measured stride; only in-game playback at plan speed can tell whether the beat matches the distance covered. Nobody has seen it in the game.
