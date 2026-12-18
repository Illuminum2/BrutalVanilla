# Feedback: meat_ribs

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 4 (one batch of three questions, two vague redraw notes, one layout question)

## What worked well

- `claim` set the issue label, the assignee and the draft pull request in one go.
- `[axes]` with `"@cooked"` made 34 members from 17 one-line source values; `build` and the grid in `preview/icons.png` showed every member with its ramps.
- `notes --questions-file` with a multiple choice ("what looks wrong" plus "which layout") turned two vague notes ("more natural", "it looks worse") into a clear redraw in one round.
- The meat guide's table of middle shades made the 32 new flesh ramps a mechanical job: bison's built ramp served as the template for all.

## What did not work

- **The review page hid Ship.** The page was started at claim time, when the card had no `[axes]` yet. `ReviewServer.default_model` is computed once at start (`model_names(folder)[0]`, `meat_ribs.bbmodel`), so after the axes were added `/api/info` returned `model: null` forever and the bottom bar said "Waiting for the agent to build the sprite…". There was no Approve or Ship button until the page was restarted. The contributor could not ship and got very frustrated. The agent also did not see the cause for a long time, because `notes --wait` printed nothing about it.
- The meat guide says a built animal's row "gets the built middle shades", but `docs/items/meat.md` is outside the files an item agent may write, so the rows for the 16 new animals are still estimates.
- `check` warns 126 times that members are close (most red meats sit within dE 10 of each other by the guide's own table). The contributor accepted it, but the warning list drowns every other warning.

## Problems found

- The review server keeps a stale `default_model` (see above): reproduce by starting `review` before the card has `[axes]`.

## Tips and tricks

- Recompute `default_model` in `info()` when the stored one is not among `looks()`, or have the page say "restart the page" instead of "building" when the card's members changed.
- Let `notes --wait` warn when the page cannot offer a sign-off (no model found) instead of waiting silently.
- Allow the item agent to update its animals' rows in `docs/items/meat.md`, or move the built middle shades into the palettes README only.
- Restart the review page after adding `[axes]` to a card.
- Summarise close-member warnings as one line per member (or per family) in `check`.

- 32 new ramps (`meat_<meat>_raw` and `_cooked` for 16 animals) are added in this pull request; other meat cuts (steak #237) can reuse them.
