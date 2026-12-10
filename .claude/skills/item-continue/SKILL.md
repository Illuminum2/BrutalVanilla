---
name: item-continue
description: Pick up an item whose work is not finished - the contributor's own claimed item in a new session, or a shipped pull request the owner asked changes on. Find where it is with `status`, pull, start the review page and go on at the right stage. Use when asked to continue, resume or finish an item or its pull request. Not for mobs.
---

# Continue an item

An item in work lives on its branch `item/<id>`. Everything about where
it is is in the repository and on GitHub, not in an earlier session: the
card's `stage`, the events and notes in `review/notes.json`, and the
pull request.

## 1. Find it

```sh
git status --short                     # must be empty, or only this item
python tools/assets.py status <id>
```

`status` names the branch and says what is next. If it says the item is
a free idea, claim it as a new item (in a new session). If it says the
item is merged, stop: updating a merged item is not built yet; tell the
contributor.

## 2. Get on its branch and current

Go into the item's worktree `.worktrees/<id>` (or make it from the main
checkout: `git worktree add .worktrees/<id> item/<id>`), `git pull`,
`git merge origin/main`. If it merged, read what changed in the guides
and skills you use, then `build <id>` and `check <id>` once and push. If
it stops with a conflict, `git merge --abort`, tell the contributor what
conflicts and wait for their word. Then run `status <id>` again.

## 3. Show it and go on

Start the review page in the background (`review <id>`), give the
contributor its address and the item's basics
([telling the contributor](../../../items/AGENTS.md#telling-the-contributor)),
and go on in the same turn with what `status` names: the open notes
first, then the stage's skill (`item-concept`, `item-icon`,
`item-held`), or [ship](../../../docs/items/workflow.md#ship) when Ship
is pressed and not yet shipped. From here your turn ends only in `notes
<id> --wait`
([your turn ends only in `notes --wait`](../../../items/AGENTS.md#your-turn-ends-only-in-notes---wait)).

For a shipped pull request the owner asked changes on: read the review
and comments `status` prints, make what they ask on this branch with the
stage's skill, build, check, commit and push.
