# Feedback: horn

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one question), icon 1 (one question, then Ship without texel notes)

## What worked well

- `claim` set `status: concept`, assigned the issue and opened the draft PR in one step; `next` put the item first.
- The `[axes]` card with `mob_axis = "source"` and `word` gave the idea's ids exactly (`ibex_horn`, `rhino_horn`, `woolly_rhino_horn`), and `check` confirmed the drops table: all eight mobs drop `horn` and all eight are values.
- The `close` warning in `check` caught saiga and musk ox both on `boar_tusk` (dE 5.7) before the hand-over; moving saiga to `crocodile_tooth` fixed it.
- `preview/icons.png` with the ramp swatches showed all eight members in one image.
- Taking each member's ramp from its mob's `texture.py` (`grep -n ramp mobs/<id>/texture.py`) gave colours that match the animals without a new ramp.

## What did not work

- The family needs four shapes (curved, the chamois's hook, the rhino cone, the woolly rhino blade), but a family has one drawing and an overlay cannot erase. I worked around it with an empty shared drawing and one overlay per axis value (the curved Sprite reused for five values). It works, but `icons.md` does not mention the pattern, and an `overlay` taking several values, or a per-value drawing, would say it more plainly.
- The idea's colours disagree with the existing mobs (bison "black", white rhino "grey-brown", but the mobs paint them `bear_muzzle` and `boar_tusk`). I followed the mobs and said so on the page; the idea template could tell the owner to check the mob's horn colour.
- Making the worktree with `git worktree add -b item/<id>` makes `claim` fail ("a branch named 'item/horn' already exists"). The worktree has to be created detached (`git worktree add --detach .worktrees/<id> origin/main`); the workflow should say that command.

## Tips and tricks

- Draw the shapes with a throwaway script (a Bezier centreline with a tapering width; the lit side above the normal, ridges every other texel along the arc, a rim where the left or upper neighbour is filled) and paste the text into `icon.py`.
- A second role `tip` with the same ramp as `horn` costs nothing and lets one member (musk ox) darken only the point.
- Run each `notes --wait` in a short shell loop that repeats while the exit code is 3.

## Problems found

- None beyond the three above.
