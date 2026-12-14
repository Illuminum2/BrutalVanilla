# The item workflow

How one item, or one family of items, goes from a backlog idea to a pull
request the project owner approves. This guide holds for items only; a
mob has its own, and nothing there applies here.

**The pipeline is not open yet.** The commands, the stages' skills and
the item's issue exist, but a merged item cannot be updated and the
placed stage does not exist. Make an item only when the owner asks for
it, unless its issue says otherwise. The rules for agents are in
[the item agent guide](../../items/AGENTS.md).

Commands run at the repository root with the virtual environment active
([setup](../setup.md)). `<id>` is the item's id, `snake_case`.

## The item's issue

Every item, or family of items, has a GitHub issue labelled `item` and
titled `<Name> (<id>)`, and every item issue has its idea file: the
owner adds an item with the **Item (owner)** issue form, and an Action
writes `backlog/items/<id>.md` from it
([backlog](../../backlog/items/README.md)). The idea links the issue
(`Issue:` under the title of `idea.md`). One `status:` label on it says
where the item is, so anyone can see on GitHub what is free and what is
in work. Keep it current as the work goes: the agent with `gh`, or the
contributor on the issue's page. Exactly one `status:` label at a time.

| When | The issue |
|---|---|
| Nobody has claimed the idea, or a claim was given up | `status: free`, no assignee |
| `claim` succeeded | `status: concept`, assigned to the contributor; the pull request description says `Closes #<n>`. `claim` does all three with `gh` and says so if it could not |
| A stage is approved and the card's `stage` set to the next one | `status: icon` or `status: held` |
| `ship` marked the pull request ready | `status: shipped` |
| The owner merges the pull request | closed by itself, through `Closes #<n>` |

```sh
gh issue edit <n> --remove-label "status: concept" --add-label "status: icon"
```

An item without the part `held` goes from `status: icon` to
`status: shipped`. A note on an earlier stage does not change the label:
it follows the card's `stage`. Comment on the issue only for what others
should know; the work itself is discussed in the pull request.

## Pull first, in a worktree of the item's own

Get the current state before anything else: `git pull` in the main
checkout. Make the item in its own worktree, `.worktrees/<id>/`, on its
branch `item/<id>`, and work only there. The main checkout stays on
`main`.

## Claim

```
python tools/assets.py next          # the free ideas; items are the lines that start with "item"
python tools/assets.py claim <id>    # in the item's worktree
```

`claim` makes the branch `item/<id>`, moves the idea to
`items/<id>/idea.md`, writes the card `items/<id>/item.toml` from the
idea's fields with `stage = "concept"`, pushes the branch (the push is
the lock: a second claim of the same id is refused) and opens a draft
pull request. If the idea has an `Issue:` line, the pull request says
`Closes #<n>` and the issue is set to `status: concept` and assigned to
you ([the item's issue](#the-items-issue)). To give up an item, close
the pull request, delete the branch, and set its issue back to
`status: free` with no assignee.

## The stages

The card's `stage` names the stage in work; an item has the concept and
then its `parts`, in the order of [the layout](layout.md#stages). For
each stage: do the work, hand it over on the review page, answer the
notes, and go on when the reviewer approved it.

```
python tools/assets.py review <id>           # start the review page; give the contributor its address
python tools/assets.py build <id>            # run icon.py: the sprites, the game files, the preview
python tools/assets.py check <id>            # the rules of the layout
python tools/assets.py notes <id>            # the open notes
python tools/assets.py notes <id> --resolve <n> --reply "..."
python tools/assets.py notes <id> --ask "..."        # tell the contributor a stage is ready to look at
python tools/assets.py notes <id> --wait             # wait for notes, an approval or Ship
python tools/assets.py status <id>           # where the item is and what is next
```

After an approval, commit and push the stage, set the card's `stage` to
the next one, set the issue's `status:` label to it and go on. The reviewer's approval on the page is not the
owner's approval of the pull request.

### The concept

The `item-concept` skill.

Write `concept.md` from `idea.md`: what the item is and does, what it is
made of, how it should read at 16×16 next to its vanilla neighbours, and
for a family what differs between the members. Settle the card: `what`,
`neighbours`, `parts`, `held` and the members' ids. `check` asks for
`concept.md` once the card leaves the concept stage.

### The icon

The `item-icon` skill.

Choose the ramps (`palettes`, `[roles]`, each member's swaps), draw the
sprite in `icon.py` and build it ([icons](icons.md)). The reviewer looks
at it on the Icon tab and writes notes on texels
([the review page](layout.md#the-review-page)).

### Held

The `item-held` skill.

Settle the card's `held`; the Held tab shows the result. Changing it
needs no build: the page makes the held model again.

## Ship

The last stage's approval is **Ship** on the review page. Then write the
feedback note `feedback/<id>.md` ([format](../../feedback/README.md)),
and:

```
python tools/assets.py build <id>
python tools/assets.py check <id>
python tools/assets.py ship <id>
```

`ship` refuses while `check` finds a problem, a note is open, the card
is not in the item's last stage, Ship is not pressed or the feedback
note is missing. Otherwise it commits the item, pushes and marks the
pull request ready for review. Set the item's issue to `status: shipped`. The owner reviews and merges it; never
merge it yourself.
