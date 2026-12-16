# Feedback: meat_haunch

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 1 (one question on the outline; Ship right after the first hand-over)

## What worked well

- `claim` set the label, the assignee and the draft pull request in one go.
- `[axes]` with `"@cooked"` and `[combinations]` made 42 members, including the redrawn vanilla `mutton` and `cooked_mutton`, from 21 one-line source values.
- The ramps already built on the ribs (#240) and chop (#243) branches covered all 21 animals, so no new ramp and no ramp question was needed. Both branches had byte-identical pork and boar ramps, so copying them is merge-safe.
- An overlay for `cooked` that both replaces the raw gleam texels and adds crust kept raw and cooked on one drawing.

## What did not work

- The review page must be restarted after `[axes]` are added to the card (the stale `default_model` that the ribs feedback describes is still there). I restarted it before the hand-over because the ribs note warned me.
- `check` warns 183 times that members are close in colour; most red meats sit within dE 10 of each other by the meat guide's own table. The list hides any other warning.
- Copying the flesh ramps over from open pull requests means the same 40 `.hex` files and README rows are added by three or more branches (ribs, chop, haunch). Whichever merges first wins; the others will need the README table conflict resolved.

## Tips and tricks

- For a meat cut, look at the open `item/meat_*` branches first: `git ls-tree --name-only origin/item/<cut> style/palettes/` shows which animal ramps exist, and a short script can copy the `.hex` files plus their README rows.
- Building `palettes` with a regex over the card catches the family id `meat_<cut>`; drop it, or `check` reports a missing palette file.

## Problems found

- The review server's `default_model` stays stale after the card gains `[axes]` (also in the ribs feedback).
- The flesh ramps for the meat cuts live only in open item pull requests, so every cut duplicates them. A shared `tools/` or palettes pull request that adds all animal ramps once would avoid the duplication and the README conflicts.
