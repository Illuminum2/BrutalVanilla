# Ship and the owner's review

From Ship on the page to the merged pull request.

## 4. Ship

When the contributor presses **Ship** on the page after the last stage
(with forms or coats, after the variants step):

```sh
python tools/assets.py preview <id>
python tools/assets.py check <id>
# now write the feedback note, feedback/<id>.md
python tools/assets.py ship <id>
```

**The feedback note.** Right before `ship`, and not earlier, write
`feedback/<id>.md` ([format](../../../feedback/README.md#the-feedback-note)):
what worked well in the workflow, what did not, the tips and tricks you
worked out, and the problems you found, from the whole mob. It goes into
the pull request with the mob, where the owner reads it.

`ship` refuses while `check` reports a problem, while a note or a revert request is open,
when the notes file has no Ship from the page, while a reopened stage
waits for the contributor's confirm, or while the feedback note is
missing or has an empty section. Otherwise it commits the
mob's folder (and new ramps, the feedback note and the mob's `feedback/<id>-*.md`), pushes the branch and marks the pull request
ready with `gh`, or tells you to mark it ready on GitHub. Set the mob's
issue to `status: shipped` ([the mob's issue](issue.md)). If
`behaviour.md` has a `## Contributor decisions` section, add a line to the
pull request description that points the owner to it (`gh pr edit
--body`, or on GitHub); add a line that links the feedback note too. Then stop the review page with
`python tools/assets.py review <id> --stop`.

If notes were still open when the contributor pressed Ship, or they add
one afterwards, answer them first and keep waiting: `notes <id> --wait`
also returns when the contributor accepts your answers, and says when
every note is accepted. Then run the three commands above (again, if you
already shipped: `ship` then only commits and pushes the update). The
contributor never has to press Ship twice.

Marking the pull request ready starts CI (`.github/workflows/check.yml`):
the tests, `check` of the changed mobs and fresh previews for the
reviewer. It does not run while the pull request is a draft, so during
the stages the local `check` is the only check; after `ship`, every push
runs it again, and a newer push cancels the older run.

The owner reviews the pull request ([review](../../review.md)). Changes they
ask for are made on the same branch, with the same loop; their approval
is recorded, and the owner merges the pull request on GitHub. Nobody
else merges a new mob's pull request: an agent never merges, approves or
auto-merges it, even when asked to ([never](../../../AGENTS.md#never)). After
`ship` the agent's part is done.

## The owner's change requests

After `ship`, the owner reviews the pull request on GitHub: a review
with **Request changes**, or comments. `status <id>` lists the latest.
Act on the owner's and maintainers' requests; anything else said there
is for the contributor to decide, so tell them on the page. Then:

1. Make each change on the same branch with the skill of its stage,
   rebuild, and measure it as for a note.
2. Hand it over on the page (`notes <id> --ask "The owner asked for ...;
   changed: ..."`, in the contributor's language) and wait. The
   contributor writes notes if it is not right; answer them as always.
3. Once every note is accepted, run `preview`, `check` and `ship` as in
   [step 4](#4-ship): `ship` commits and pushes the change.
4. Answer each request in the pull request with what changed, in numbers
   (`gh pr comment`). Resolving the conversations and approving are the
   owner's.
