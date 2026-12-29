---
name: mob-continue
description: Pick up a mob whose work is not finished - the contributor's own claimed mob in a new session, a draft pull request someone else left, a shipped pull request the owner asked changes on, or an open update of a merged mob. Find where it is with `status`, pull, start the review page and go on at the right step. Use when asked to continue, resume, finish or take over a mob or its pull request.
---

# Continue a mob

A mob in work lives on one branch: `mob/<id>` from its claim, or
`update/<id>-<n>` for an update of a merged mob. Everything about where
it is is in the repository and on GitHub, not in an earlier session:
the card's `stage`, the events and notes in `review/notes.json`, and the
pull request. The process is in
[continuing a mob](../../../docs/mobs/workflow/continue.md).

## 1. Find it

```sh
git status --short                     # must be empty, or only this mob
python tools/assets.py status <id>
```

Without an id from the contributor: list their open mob pull requests
(`gh pr list --author @me --state open`) and, if there are several, ask
which one in the conversation (the page does not run yet). A new mob or
an update is not started here.

`status` names the branch the mob is in work on. If it says the mob is
merged and nothing is in work, this is an update, not a continuation:
follow `mob-update` in a new session. If it is a free idea, claim it as a
new mob (in a new session).

## 2. Get on its branch and current

As in [step 0](../../../docs/mobs/workflow/worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own): go into the
mob's worktree `.worktrees/<id>` (or make it from the main checkout with
`git worktree add .worktrees/<id> <branch>`, the branch `status` names), `git pull`, `git merge origin/main`, read what changed in
the guides if it merged, `build <id>` and `check <id>` once, push. Then
run `status <id>` again: now it shows the card, the approvals, the open
notes, the last events and the pull request, and its `next:` line.

## 3. Show it

Start the review page in the background (`review <id>`) and give the
contributor its address and the mob's basics, with the stage it is at
and its issue link ([telling the contributor](../../../mobs/AGENTS.md#telling-the-contributor)),
then go on at once with step 4, in the same turn: the address is not a
place to stop. From here your turn ends only in `notes <id> --wait`
([your turn ends only in `notes --wait`](../../../mobs/AGENTS.md#your-turn-ends-only-in-notes---wait)).
In a checkout where the page never ran, the first `notes --wait` hands
over every past event once: that is history, act only on the open notes
and what `status` says.

## 4. Go on where it stands

Follow the `next:` line of `status`, with the skill of the stage it
names:

- **A stage in work** (`concept`, `model`, `texture`, `animated`): read
  that stage's skill and the files it adds
  ([script reference](../../../docs/reference/mob/README.md)), see what is already done
  (`measure <id>`, the turnaround), finish it and hand it over.
- **Open notes or a reopened stage:** answer them as in
  [step 3](../../../docs/mobs/workflow/review-loop.md#3-show-it-ask-change-answer) and
  [back to an earlier stage](../../../docs/mobs/workflow/going-back.md#back-to-an-earlier-stage).
- **An approved stage with the card not moved on:** commit and push it,
  set the card's next `stage`.
- **Ship pressed, not shipped:** [step 4](../../../docs/mobs/workflow/ship.md#4-ship).
- **Shipped, with the owner's review or comments:**
  [the owner's change requests](../../../docs/mobs/workflow/ship.md#the-owners-change-requests).
  Act on the owner's and maintainers' requests only.
- **Shipped, nothing asked:** say so on the page; there is nothing to do
  until the owner asks for changes. Never merge or approve it.
- **An update:** go on with `mob-update` from its step 3.

**Someone else's pull request.** Take it over only with the earlier
author's word, or the owner's if they left it; the contributor gets that
in the mob's issue. Then assign the issue to the contributor, add their
name to the card's `authors` (keeping the earlier names) and push on the
same branch. The earlier approvals stand: show the mob on the page
first, and reopen a stage the contributor disagrees with. Reference
images are not committed; gather them again when the stage needs them.

## Done when

The mob is back in the normal loop on its own branch: the page runs, the
contributor has its address, and the step `status` named is in work.
From there the stage's skill decides when it is done.
