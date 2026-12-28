# Changing a merged mob

One mob, one issue or many mobs at once, after the merge.

## Bulk updates

For one fix across several merged mobs, follow the
[shared work rules](../../../CONTRIBUTING.md#shared-work). Start one branch
from current `origin/main` and open one draft PR listing the affected mobs.
Skip the single-mob `update` and `ship` commands, which manage their own PR.
Keep the usual review and checks for each mob. Run `python tools/assets.py
play <id>` when play data changes and `python tools/assets.py check <id>`
for each mob. Prefer one commit per mob. Record visual checks for animation
changes and any untested cases in the PR. Mark it ready on GitHub once the
batch is complete. Split only where review or ownership needs it.

## Updating a merged mob

A merged mob is changed by an update: its own branch and pull request,
with the mob opened on the review page as it was just before Ship. It
starts in a new session, on a current `main`; the skill `mob-update` is
the procedure.

```sh
git pull                               # in the main checkout, on main
git worktree add --detach .worktrees/<id> origin/main
cd .worktrees/<id>
python tools/assets.py update <id> --reason "A longer tail, as asked in #57"
python tools/assets.py review <id>
```

`update` refuses while the mob is not merged (continue it on
`mob/<id>`) or while an earlier update of it is open (continue that).
Otherwise it makes the branch `update/<id>-<n>` from `main` (the first
update is `-1`, the next `-2`), adds an `update` event to the mob's
notes with the reason, commits, pushes (the push is the lock, as for a
claim) and opens a draft pull request titled `<Name> (<id>): update`.
The event takes the mob back to just before Ship: every approval
stands, and the page shows all tabs and the **Ship** bar. The mob's
issue stays closed, and its label stays `status: shipped`.

Then it is the loop of a finished mob. The contributor writes notes on
any tab (a small change of that stage), or reopens a stage for a bigger
one (a detour, [back to an earlier stage](going-back.md#back-to-an-earlier-stage)).
Change `build.py` or `texture.py` with the stage's skill, rebuild so the
later stages are regenerated, measure, and answer each note in numbers.
When the reason says what to change, make that first and hand it over
with `--ask`. Keep to what the update is for: the rest of the mob was
approved.

When the contributor presses Ship, run `preview`, `check` and `ship` as
in [step 4](ship.md#4-ship). On the update's branch, `ship` commits "Ship the
update of <id>", pushes and marks the pull request ready. In the same
pull request, remove the `[approved]` dates of every changed stage and
the stages after it ([approval](../../review/pull-request.md#approval)), and add to the
mob's feedback note `feedback/<id>.md` a line under each heading that
starts with `Update <n>:`. Then it is reviewed like a mob's pull
request.

## Picking an open issue

An open issue labelled `animations` or `variants` asks for a change to a
merged mob: the animations its rig wants and one or two of its own, or
its forms and coats ([forms and coats](../layout/forms-and-coats.md#forms-and-coats)). Anyone may pick a free one. It is done as an update:
it continues from the mob as it is on `main`, with every earlier approval
standing, so read the card, `behaviour.md` and `check <id>` before
changing anything. It starts in a new session, like any update.

```sh
git switch main
git pull
python tools/assets.py next                                   # free issues first
python tools/assets.py update <id> --issue <n> --reason "Animations from #<n>"
python tools/assets.py review <id>
```

`update --issue` does what `update` does
([updating a merged mob](#updating-a-merged-mob)), puts `Closes #<n>` in
the pull request and assigns the issue to you with `status: animated`.
Then follow the skill `mob-update` with `mob-animation`: the issue says
what to add, rename or split, and `check <id>` warns about everything the
rig wants, every old name and every line of an old `[variants]`, so its
warnings are the checklist. Names come from the
[animation vocabulary](../animating/vocabulary.md#the-vocabulary) and the
[variant vocabulary](../../../style/variants.toml). One mob has one open update
at a time, so with both kinds of issue open one update may take both:
pick one with `--issue` and add `Closes #<other>` to the pull request. A later session
continues it like any open update ([continuing a mob](continue.md)).
When it is shipped, set the issue to `status: shipped`. To give it up,
close the pull request, delete the branch, and set the issue back to
`status: free` with no assignee.

A mob that is not merged yet gets no such issue: the owner asks for the
same in its pull request ([the owner's change requests](ship.md#the-owners-change-requests)).
