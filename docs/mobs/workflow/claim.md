# Claiming an idea

How to pick a mob and make it yours.

## 1. Claim the next idea

```sh
git pull                               # in the main checkout (step 0), if not done in this session yet
python tools/assets.py next            # the ideas nobody has claimed, and the free open issues
git worktree add --detach .worktrees/<id> origin/main
cd .worktrees/<id>
python tools/assets.py claim <id>      # in the mob's worktree
```

`next` lists two kinds of work: free open issues on merged mobs first
(work such as missing animations, picked as in
[picking an open issue](update.md#picking-an-open-issue)), then the backlog's
ideas. Either may be taken; an issue is a smaller piece of work.

`next` fetches the remote and lists the ideas in [backlog/](../../../backlog/README.md)
that have no branch `mob/<id>` there. `claim` makes the branch `mob/<id>`
from the remote's `main`, moves `backlog/<id>.md` to `mobs/<id>/idea.md`
(and the concept image `backlog/concepts/<id>.png`, if there is one, to
`mobs/<id>/concept.png`),
writes the mob card `mobs/<id>/mob.toml` from the idea with
`stage = "concept"`, commits and pushes the branch. The push is the lock:
the remote refuses a second branch of the same name, so if someone claimed
the idea a moment earlier, `claim` says so and leaves the worktree as it
was; remove it (`git worktree remove .worktrees/<id>` from the main
checkout) and choose another idea. Then it opens a **draft pull request** with `gh` if the
GitHub CLI is installed, or prints the address to open one by hand.

**Then go straight on, in the same turn, without asking:** start the
review page (step 3), write its address and the mob's basics, and begin
the concept stage with the `mob-concept` skill. The claim is the
contributor's go-ahead for the concept; from here on they answer on the
page, and your turn ends only in `notes <id> --wait`
([your turn ends only in `notes --wait`](../../../mobs/AGENTS.md#your-turn-ends-only-in-notes---wait)).

**Which idea.** If the contributor named a mob, claim that one. Otherwise
show them `next`'s list in a line or two and let them pick; if they say
"any" or do not care, take the first. Never claim more than one at a time.

One pull request holds one mob, from the claim to the end. Contributors
have write access, so the branch lives in this repository, not a fork. To
give up an idea, close the pull request, delete the branch, and set its
issue back to `status: free` with no assignee; it is free again.
