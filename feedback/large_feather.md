# Feedback: large_feather

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one question: one parrot feather or one per coat), icon 1 (one question on the rim, then Ship without texel notes)

## What worked well

- `claim` in a detached worktree set the issue to `status: concept`, assigned it and opened the draft PR in one step.
- `[combinations]` gave the ostrich its own id (`ostrich_plume`) while `ids = "{source}_feather"` named the other six; `check` accepted a non-vanilla id there.
- Every member's colour came from ramps the mobs already use (`capercaillie_dark`, `heron_plumage`, `parrot_red` and `parrot_blue`), so no new ramp was needed.
- `preview/icons.png` showed that the vulture on `marmot_fur` read as light brown, not the idea's brown-black, before the hand-over; `panda_brown` fixed it.

## What did not work

- `Sprite` has no way to copy a layer or turn one role into another. A pale tip or base on the same drawing (a tip on four birds, a base on the eagle) needed a helper in `icon.py` that rebuilds the drawing and `put`s the vane's texels again in the `mark` role. An overlay per member that swaps a role inside a region, or `Sprite.copy()`, would make this shorter.
- `vane` has 5 steps and `mark` 4, so the helper has to rescale steps by hand (`round(step * 3 / 4)`); `build` refused step 4 on `mark`. The proportional mapping the guide describes for swapped ramps does not apply to a second role, which is easy to miss.
- As with horn, a family with two shapes needs an empty shared sprite and one overlay per value (seven here), because an overlay cannot erase.

## Tips and tricks

- Generate a diagonal shape with a throwaway script in diagonal coordinates (`a = x - y` along, `c = x + y - 16` across) with a width table per `a`, then paste the text into `icon.py` and touch it up.
- The same `a = x - y` gives a clean rule for "the tip" and "the base" of anything lying from lower left to upper right.

## Problems found

- None beyond the above.
