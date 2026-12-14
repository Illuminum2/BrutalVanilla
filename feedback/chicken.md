# Feedback: chicken

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (questions), model 1, texture 0, animated 2, variants 6

## What worked well

- Starting from the capercaillie's `build.py` (the closest bird): its `BODIES` table per form, `both()`, `forage_tilt()` and the `sleep` timeline carried over almost unchanged, and the forms built first time because every pose reads the form's own boxes (`body_drop`, the beak's lowest point).
- `gait.walk` with a two-leg table and `body_motion(pitch=<function>)` for the run: the legs are solved under the tipped body, feet slide 0.02-0.08 texel on all three models without tuning.
- `notes --resolve` with the diff it records made the contributor's revert (note 4 undoing note 3) a single `git apply -R` of `review/changes/<hash>.diff`.
- The texture painted by rules on position carried over to the rooster and the chick once the eye and face were placed from the head box instead of fixed numbers; `build --compare` confirmed the hen's texture unchanged after the rewrite.

## What did not work

- Placing the eye: I first wrote "1 texel behind the front edge" as the texel centred at z -4.5, which is the front column; `ascii --cube head --face east` showed it at once. Easy to get wrong, easy to check.
- The rooster's tail took five rounds (an upright block read as something rude, then a straight plume, a tuft with a sickle plate, a shorter one) before the two-options choice settled it. Offering two built tails after the second round would have saved three.
- Options could not be previewed by the agent ([chicken-options-no-preview](chicken-options-no-preview.md)).
- The rework rule needs an Exceptions line nobody adds ([chicken-rework-exception](chicken-rework-exception.md)).

## Tips and tricks

- For a bird's head bob, key the head's position z as a sawtooth with a period of half the walk cycle: drift back over 75 % of the step and snap forward in the last 25 %, ending at the footfall.
- Put a form's eye and face marks relative to its head box (`head.to[1] - 2` for the eye row, `head.from_[2] + 1` for its column): the same rule then serves a hen, a rooster and a chick.
- A coat on a ramp of another length: add an offset to the plumage rule per (form, coat) instead of rewriting the rule; keep it in one table (`PLUMAGE` in `texture.py`).
- To make the feet end inside the body when sitting, move the legs up by the body's lowest box and 1 texel inwards (`pos(-1, drop, 0)` on the right, mirrored).

## Problems found

- `joints` has no `--model`, so the forms' joints cannot be checked (as `alpine_ibex-joints-no-variants.md` says); I checked the forms' walks with `measure --model ... --animation`.
- `joints --animation` reports a "gap" between a wing and a leg that only touch along one edge at rest (CHECK on run, fly, sleep, lay_egg); not a joint, but it is flagged like one.
