# Feedback: golden_eagle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (update 1; the first version was shipped without a feedback note)
- Rounds: update 1: no notes, shipped after one handover

## What worked well

- Update 1: keeping the old flight unchanged under its new name (`glide`) and starting `fly` and `land` in the same `GLIDE` pose made the joins exact without touching an approved motion.
- Update 1: `joints` on the approved flight gave the bar for the new one: its wings sink 1.18 texels into the body, so 1.4 in `fly` and `land` was worth fixing and 1.2 was not.

## What did not work

- Update 1: `build` takes about two minutes with 13 animations and `check` over five with other sessions running ([golden_eagle-slow-animation-fit.md](golden_eagle-slow-animation-fit.md)).
- Update 1: `measure --animation` prints every part's rotation at every frame; with 140 frames the foot heights, the part that was needed, come after more than a thousand lines.
- Update 1: a foot that dips between two sampled frames is easy to miss: the stretched foot in `wake_up` first measured 0.14 texel in the ground, and 0.33 at 200 samples per second.

## Tips and tricks

- Update 1: a leg swung back about its hip dips its toes first, by `sqrt(h^2 + t^2) - h` (h the hip's height, t the toe's reach in front of it; here 6 and 2, so 0.32 texel, at 18 degrees). Lift the leg by 1 texel in the stretched pose and it clears the ground the whole way.
- Update 1: to work on one animation, import `build.py` in a throwaway script, replace the other animation functions with ones that do nothing, and measure the result: 15 to 50 seconds instead of minutes.
- Update 1: to find a wing angle that does not cut through the body, sweep the angles in a throwaway script with `joints.pose` and `joints.Contact` (seconds for hundreds of poses) before building anything. Turning the wing 20 degrees about its own span took the `wake_up` wing stretch from 2.5 to 1.4 texels.
- Update 1: legs at the root do not move with the body, so a landing needs the same height curve on `body` and both legs; coming down 1.5 texels keeps the feet clear while they swing forward.

## Problems found

- Update 1: the feet swing up to 0.37 texel below y = 0 in the approved `take_off` and `stoop` as the legs swing through; left as approved.
- Update 1: the card still has the old `[variants]` table; issue #62 asks for that change.
- Update 1: `ship` can cancel its own CI run ([golden_eagle-ship-cancels-its-own-ci.md](golden_eagle-ship-cancels-its-own-ci.md)).
- Update 1: `review <id> --stop` stopped the page but ended in a traceback (`http.client.IncompleteRead`): the server closed before its answer was read.
