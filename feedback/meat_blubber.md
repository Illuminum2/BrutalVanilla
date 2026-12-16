# Feedback: meat_blubber

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 3

## What worked well

- `docs/items/meat.md` had the walrus, seal and orca rows and the shared ramps (`meat_skin_dark`, `meat_fat_blubber`, `meat_fat_cooked`, `meat_browning`), so the card needed no new colours of its own.
- A sibling cut's card and `icon.py` (`item/meat_ribs`) was the fastest template for `[axes]`, roles and a `cooked` overlay.
- `--questions-file` put three questions (rim, seal vs walrus, copied ramps) up at once and they came back in one round.

## What did not work

- The flesh ramps of seal and walrus live only on open pull requests (`item/meat_steak` has seal and walrus, `item/meat_ribs` has walrus), and the two walrus ramps differ. A new cut has to copy one, and the pull requests will conflict on merge. Shared meat ramps would be better merged to `main` once, before the cuts.
- The contributor asked for a blubber block crafted from the items (slime/honey style). The pipeline has no placed stage, so it could not be made and took two rounds to explain; the item issue form could say up front that a block is out of scope.
- Questions put on the page cannot be taken back: `--withdraw` only takes back approvals, so questions overtaken by a message in the conversation stayed open.
- Every command from the worktree prints two `RuntimeWarning: Unexpected value in sys.prefix` lines when the venv is called as `../../.venv/bin/python` (see `addax-worktree-venv-warnings.md`).

## Tips and tricks

- For an orca-like "blubber only" member, set its `flesh` to `meat_fat_blubber` and `cooked` to `meat_fat_cooked`: the meat strip then reads as fat, with no new ramp.
- A rim can be added to a finished drawing by a short script that swaps every texel next to an empty one for step 0 of its role; keep the legend characters per role.
- Seal and walrus members of one cut stay under `check`'s dE 10 when only a thin strip differs; ask the contributor once instead of forcing them apart.

## Problems found

- The notes tool printed a change diff path under `mobs/meat_blubber/review/changes/` for an item (`--resolve`), a mob path in the item pipeline.
- `meat_seal_*` and `meat_walrus_*` ramps differ between `item/meat_steak` and `item/meat_ribs`.
