---
name: mob-update
description: Change a mob that is already merged - start an update branch with `update`, which opens the mob on the review page as it was just before Ship with every approval standing, make the change the update is for, answer the contributor's notes and ship the update as its own pull request. Use when asked to change, fix, improve or update a merged mob, or when picking an open issue (such as missing animations) from `next`.
---

# Update a merged mob

For one fix across several merged mobs, use
[bulk updates](../../../docs/mobs/workflow/update.md#bulk-updates) instead of the
single-mob steps below.

An update is a small pull request of its own for a mob that is on
`main`: the mob opens on the review page as it was just before Ship, the
contributor says what to change with notes, and Ship ends it. The
process is in
[updating a merged mob](../../../docs/mobs/workflow/update.md#updating-a-merged-mob).
An update starts in a new agent session, like a new mob.

## 1. Check it is an update

```sh
git status --short                     # in the main checkout: must be empty
git pull                               # the main checkout stays on main
python tools/assets.py status <id>
```

`status` must say the mob is merged and nothing is in work. If its claim
is still unmerged, or an update of it is open, continue that instead
(`mob-continue`).

## 2. Start it

Settle the reason with the contributor first, in the conversation (the
page does not run yet): what should change and why, in one English line (a playtest note, an issue number, a new rule
of the style guide). Then:

```sh
git worktree add --detach .worktrees/<id> origin/main    # the update's own worktree
cd .worktrees/<id>                                      # every later command runs here
python tools/assets.py update <id> --reason "A longer tail, as asked in #57"
python tools/assets.py review <id>       # in the background
```

For an open issue picked from `next` (labelled `animations`), add
`--issue <n>` and take the reason from the issue:

```sh
python tools/assets.py update <id> --issue <n> --reason "Animations from #<n>"
```

`update` makes `update/<id>-<n>`, takes the mob back to just before
Ship, pushes and opens the draft pull request; with `--issue` the pull
request closes the issue, which is assigned to you with `status: animated`. Give the contributor the
page's address and the mob's basics, saying it is an update and what
for, and go on at once with step 3, in the same turn. From here your
turn ends only in `notes <id> --wait`
([your turn ends only in `notes --wait`](../../../mobs/AGENTS.md#your-turn-ends-only-in-notes---wait)).

## 3. Change it

Read the card, `behaviour.md`, and the skill of every stage the change
touches. Then:

- For an issue's animations, use the skill `mob-animation` and the
  [vocabulary](../../../docs/mobs/animating/vocabulary.md#the-vocabulary): make what the
  issue lists and every warning `check <id>` gives about the rig's wanted
  animations and old names, write each into the card's `[animations]`
  (and `behaviour.md`'s table), and hand them over one or a few at a time.
- When the reason says what to change, make that first: change
  `build.py` or `texture.py` with that stage's skill
  ([script reference](../../../docs/reference/mob/README.md)), `build`, `preview`,
  `check`, measure, and hand it over with `notes <id> --ask "..."` and
  the numbers.
- Otherwise hand the mob over as it is (`--ask "The mob is open for the
  update: ... Write a note on any tab, or reopen a stage."`) and wait.
- Each note is a change of its tab's stage; a reopened stage is a detour
  ([back to an earlier stage](../../../docs/mobs/workflow/going-back.md#back-to-an-earlier-stage)).
  After a model change, rebuild with `build <id> --compare` and look only
  at the cubes it lists; after a change to the legs or body, check the
  walk with `measure <id> --animation walk`.
- Keep to what the update is for. The rest was approved; a wish beyond
  it gets one line on the page suggesting a separate update.

Forms and coats are part of the mob: rebuild every form the change
reaches (`build <id> --form <name>`, or `--variant <name>` for a card
with the old `[variants]`), and `check` checks them all with every coat.
An issue that asks to change `[variants]` into `[forms]` and `[coats]`
follows `check`'s warnings: each says where a variant goes now.

## 4. Ship it

When the contributor presses Ship: in `mob.toml`, remove the
`[approved]` dates of every stage you changed and the stages after it
([approval](../../../docs/review/pull-request.md#approval)); add a line starting
`Update <n>:` under each heading of `feedback/<id>.md`; then `preview`,
`check` and `ship` as in [step 4](../../../docs/mobs/workflow/ship.md#4-ship).
`ship` commits "Ship the update of <id>", pushes and marks the pull
request ready. For an issue, set it to `status: shipped`
(`gh issue edit <n> --remove-label "status: animated" --add-label "status: shipped"`).
Stop the review page.

## Done when

The change the update is for is made and answered in numbers, every
note is accepted, the contributor pressed Ship, `check` is clean, the
approval dates of changed stages are removed, and `ship` marked the
pull request ready.
