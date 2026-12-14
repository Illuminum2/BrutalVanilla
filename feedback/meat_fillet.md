# Feedback: meat_fillet

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 1 (the rim question)

## What worked well

- The fish cutlet's card was a ready template: the same axes, roles and
  ramps fit the fillet unchanged, so the icon took one draft.
- `claim` in a detached worktree worked as the previous item session
  noted.

## What did not work

- The pike and shark flesh ramps live only on the unmerged
  `item/meat_cutlet` branch. This branch copies them byte for byte, so
  both pull requests add the same four `.hex` files and README rows;
  whichever merges second must drop or reconcile them.
- `--question` needs `--header`, which the item skills and guides do
  not mention; the first call failed.

## Tips and tricks

- For a fish cut, reuse the cutlet's `[axes]` block verbatim; only the
  drawing differs.

## Problems found

- No shared place for ramps made by a sibling item that is still in
  review: a per-animal ramp should perhaps land on `main` on its own
  before the cuts that use it.
