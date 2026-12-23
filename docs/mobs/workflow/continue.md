# Continuing a mob

How a new session picks up a mob that is not finished.

Work on a mob that is not finished is continued in a new session: the
contributor's own claimed mob on another day or computer, a draft pull
request someone else left, a shipped one the owner asked changes on, or
an open update. The skill `mob-continue` is the procedure. It starts with:

```sh
python tools/assets.py status <id>
```

`status` fetches and says where the mob is, and changes nothing: the
branch it is in work on (`mob/<id>`, or `update/<id>-<n>`), the card's
stage, what the page approved, Ship, a reopened stage, the open notes,
the last events, the review page's address if it runs, the pull
request with its latest reviews and comments (with `gh`), and the next
step. On another branch it says only which branch the mob is on. Then
go into the mob's worktree and pull as in
[step 0](worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own), run `status` again, start the
review page and give the contributor its address and the mob's basics,
and go on at the step `status` names, with the skill of that stage.

In a checkout where the review page never ran (a new clone, another
computer), the first `notes --wait` hands over every past event once,
since `review/handling.json` is not committed: they are history. Act on
the open notes and what `status` says, not on old approvals.

**Someone else's pull request.** A mob claimed by someone else is taken
over only with their word, or the owner's if they left it: the
contributor gets it in the mob's issue. Then assign the issue to the
contributor, add their name to the card's `authors` (keeping the
earlier names) and push on the same branch, so the pull request stays
one. The earlier approvals stand; show the contributor the mob on the
page first, and a stage they disagree with is reopened
([back to an earlier stage](going-back.md#back-to-an-earlier-stage)). The reference
images were never committed: gather them again (`mob-concept`) when the
stage needs them.
