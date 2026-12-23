# The mob's issue

Which labels and assignee the issue has at each step.

Every mob has a GitHub issue labelled `mob` and titled `<Name> (<id>)`,
and every mob issue has its idea file: the owner adds a mob with the
**Mob (owner)** issue form, and an Action writes `backlog/<id>.md` from
it ([backlog](../../../backlog/README.md)). The idea links the issue (`Issue:`
under the title of `idea.md`). One
`status:` label on it says where the mob is, so anyone can see on GitHub what is
free and what is in work. Keep it current as the work goes: the agent
with `gh`, or the contributor on the issue's page (contributors have
write access). Exactly one `status:` label at a time.

| When | The issue |
|---|---|
| Nobody has claimed the idea, or a claim was given up | `status: free`, no assignee |
| `claim` succeeded | `status: concept`, assigned to the contributor; the pull request description says `Closes #<n>`. `claim` does all three with `gh` and says so if it could not |
| A stage is approved and the card's `stage` set to the next one | `status: model`, `status: texture` or `status: animated` |
| `ship` marked the pull request ready | `status: shipped` |
| The owner merges the pull request | closed by itself, through `Closes #<n>` |

```sh
gh issue edit <n> --remove-label "status: concept" --add-label "status: model"
```

A note on an earlier stage or a reopened stage does not change the label:
it follows the card's `stage`. Comment on the issue only for what others
should know (a question for the owner, a reason to give up); the work
itself is discussed in the pull request.

Work on a mob that is already merged, such as the animations it still
needs or its forms and coats, has issues of its own: labelled
`animations` and titled `<Name> (<id>): animations` (the owner's
**Animations (owner)** form), or labelled `variants` and titled
`<Name> (<id>): forms and coats` (**Forms and coats (owner)**). Their `status:` label goes from
`status: free` to `status: animated` when picked (`update --issue` sets
it) and to `status: shipped` after `ship`; the update's pull request
closes it ([picking an open issue](update.md#picking-an-open-issue)).
