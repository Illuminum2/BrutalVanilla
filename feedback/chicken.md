# Feedback: chicken

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (questions), model 1, texture 0, animated 2, variants 6

## What worked well

- Starting from the capercaillie's `build.py` (the closest bird): its `BODIES` table per form, `both()`, `forage_tilt()` and the `sleep` timeline carried over almost unchanged, and the forms built first time because every pose reads the form's own boxes (`body_drop`, the beak's lowest point).
- `gait.walk` with a two-leg table and `body_motion(pitch=<function>)` for the run: the legs are solved under the tipped body, feet slide 0.02-0.08 texel on all three models without tuning.
- `notes --resolve` with the diff it records made the contributor's revert (note 4 undoing note 3) a single `git apply -R` of `review/changes/<hash>.diff`.
- The texture painted by rules on position carried over to the rooster and the chick once the eye and face were placed from the head box instead of fixed numbers; `build --compare` confirmed the hen's texture unchanged after the rewrite.

Update 1: `gait.stride_from_swing` on each form's measured leg gave the stride for every swing/duty pair in one throwaway script (hen leg 4, rooster 5, chick 2 texels), so the run hit 3.38 blocks/s (plan 3.4, factor 2.0 -> 1.0) at the first build; waiting for the page to choose its language before the first `--ask` avoided sending the hand-over twice, and the contributor shipped it at once.

## What did not work

- Placing the eye: I first wrote "1 texel behind the front edge" as the texel centred at z -4.5, which is the front column; `ascii --cube head --face east` showed it at once. Easy to get wrong, easy to check.
- The rooster's tail took five rounds (an upright block read as something rude, then a straight plume, a tuft with a sickle plate, a shorter one) before the two-options choice settled it. Offering two built tails after the second round would have saved three.
- Options could not be previewed by the agent ([chicken-options-no-preview](chicken-options-no-preview.md)).
- The rework rule needs an Exceptions line nobody adds ([chicken-rework-exception](chicken-rework-exception.md)).

Update 1: one swing serves all forms, so the longest legs sink most: swing 36 left the rooster's feet 0.13 texel deep in the run (hen 0.03), under the aim but near it; swing 34 at 0.235 s was no better overall (hen sink 0.06, rooster 0.11). `fly` cannot get a natural speed: `play.py` reads a stride only for a clip played by distance with legs on the ground.

## Tips and tricks

- For a bird's head bob, key the head's position z as a sawtooth with a period of half the walk cycle: drift back over 75 % of the step and snap forward in the last 25 %, ending at the footfall.
- Put a form's eye and face marks relative to its head box (`head.to[1] - 2` for the eye row, `head.from_[2] + 1` for its column): the same rule then serves a hen, a rooster and a chick.
- A coat on a ramp of another length: add an offset to the plumage rule per (form, coat) instead of rewriting the rule; keep it in one table (`PLUMAGE` in `texture.py`).
- To make the feet end inside the body when sitting, move the legs up by the body's lowest box and 1 texel inwards (`pos(-1, drop, 0)` on the right, mirrored).

Update 1: to keep a bird's head steady in a run with a rocking body, key the head's pitch as minus the body's rock from one shared function (`run_rock`), not as a wave of its own.

## Problems found

- `joints` has no `--model`, so the forms' joints cannot be checked (as `alpine_ibex-joints-no-variants.md` says); I checked the forms' walks with `measure --model ... --animation`.
- `joints --animation` reports a "gap" between a wing and a leg that only touch along one edge at rest (CHECK on run, fly, sleep, lay_egg); not a joint, but it is flagged like one.

Update 1: `joints --animation run` flags both legs cutting 1 texel into the body at the furthest swing; the approved run did the same at swing 32, so it comes from the legs sitting 1 texel inside the body, not from the speed.
