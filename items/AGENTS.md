# Agent guide: items

The item pipeline's guide: you are helping a contributor make an item,
or a family of items that share one drawing, as a 16×16 sprite with the
game files that show it in the inventory and in the hand. It adds to the
[agent guide](../AGENTS.md), whose rules on language, reference images
and what you never do hold here too. It holds for items only: a mob has
its own pipeline ([pipelines](../AGENTS.md#pipelines-find-yours-first)),
and none of its guides, skills or stages apply here.

**The pipeline is not open yet.** Make an item only when the owner asks
for it, unless its issue says otherwise. Every item has an issue
labelled `item`, written with the **Item (owner)** form; `claim` sets it
to `status: concept`, and you keep its `status:` label at the card's
stage ([the item's issue](../docs/items/workflow.md#the-items-issue)). The stages are the concept, the icon and how it is held; the
placed stage (a block in the world), an item's own 3D model in the hand
and updates of a merged item do not exist yet. If a task needs one of
them, say so and stop; do not build it another way.

Follow [the workflow](../docs/items/workflow.md): claim, concept, icon,
held, ship. `python tools/assets.py status <id>` says where a claimed
item is and what is next.

**Pull first.** Before anything else in a session, get the current
state from GitHub: the guides, skills and tools change often.

**One worktree per item.** Make each item in its own git worktree,
`.worktrees/<id>/`, on its branch `item/<id>`, and work only there; the
checkout you started in stays on `main`. Never switch its branch or
touch another asset's worktree.

**A new item starts in a new agent session**, never in one that already
worked on another asset or on anything else. Asked to start one in a
used session, say so and ask the contributor for a new session.
Continuing their claimed item in a later new session is fine.

## Your turn ends only in `notes --wait`

Once an item is claimed, the contributor talks to you on the review
page, not in the conversation. So you never end your turn in the
conversation to wait for them:

- **Go on by yourself.** After `claim`, start the review page, write its
  address and the item's basics, and begin the concept stage at once, in
  the same turn, with the `item-concept` skill. After a stage's
  approval, go straight on to the next stage.
- **When nothing is left to do, run `python tools/assets.py notes <id>
  --wait`** in the foreground: after handing a stage over (`--ask`),
  after asking (`--question`), after answering notes (`--resolve`). Act
  on what it hands you, then wait again. `NOTHING YET` means run the
  same command again at once, however long the contributor takes.

A turn ends in the conversation only: before a claim, to settle which
idea to take; when asked to start a new item in a used session; when
`git pull` or `git merge` stops with a conflict; after `ship` marked the
pull request ready; or when the contributor tells you there to stop.

## Reading order

1. [The workflow](../docs/items/workflow.md): the steps and commands.
2. [The style guide](../style/style-guide.md), section Textures: the
   palette and shading rules. Its Models and Animation sections are for
   mobs. It has no rules for sprites of their own yet (an outline, how
   much of the 16×16 an item fills): where it is silent, look at the
   item's vanilla neighbours and ask the contributor on the page.
3. [The layout](../docs/items/layout.md): the folder, the card, the
   stages, the review page and the rules `check` enforces.
4. [Icons](../docs/items/icons.md): how `icon.py` draws a sprite.
5. The skill of the stage you are in, and the item's card and idea.
6. [Reading a reviewer's words](../docs/vocabulary.md) when a note uses
   words like "flat" or "softer".
7. [Meat](../docs/items/meat.md) for a meat item: the cuts, the flesh
   ramps and how raw becomes cooked.
8. [Drops](../docs/items/drops.md) for an item a mob drops: which mobs
   drop it, in `style/drops.toml`.

## Skills

One skill per stage, in `.agents/skills/` (copied to `.claude/skills/`
for Claude Code): `item-concept`, `item-icon`, `item-held`. Each is the
procedure for its stage and ends with when the stage is done.
`item-continue` picks up an item in work.

## Telling the contributor

- Once the review page runs, give the contributor its address (the
  `http://127.0.0.1:<port>/` that `review` prints) together with the
  item's basics: name and id, what it is, the items its folder makes,
  how it is held and the stage it is at. Give the address again whenever
  the page is started anew. Write it and keep working in the same turn.
- Ask every question on the review page, never in the conversation:
  `notes <id> --question ...` pops it up over the page, and `notes <id>
  --wait` brings the answers ([questions](../docs/review/answering-questions.md#questions)).
  `--ask` messages only tell.

## Notes

Answer a note on a texel with what you changed, as texels and ramp
steps: "(13, 3) from step 3 to step 2 of blade". `notes` names texels as
`(x, y)`, x from the left and y from the top, as `icon.py` counts them.
A note on a member of a family is about the shared drawing or about
that member's ramps: say which you changed, since the drawing changes
every member.

The contributor answers your answer in the same note: they accept it,
add further instructions (carry out the latest), or ask you to revert it
(undo what you changed for that answer and keep what later notes built
on top).

**Push back, once, on the page** (a `--question`, so the contributor
decides) when a request cannot be read at 16×16, would make the item
look like a vanilla item it is not, or breaks the style guide. Say what
the problem is and the nearest alternative. If they still want it, do
it. Never argue taste.

## Feedback on the repository

Both for what would make the next item go better, not for the item's
design ([format](../feedback/README.md)):

- **A problem, at once.** When the workflow, a tool, the review page or
  a guide or skill gets in your way, write it down at that moment in
  `feedback/<id>-<slug>.md`: what happened and what would help. Commit
  it with the item's stage commits.
- **The feedback note, right before the pull request is made ready.**
  After the contributor pressed Ship and before you run `ship`, write
  `feedback/<id>.md` about the whole item, with the four headings the
  format names. `ship` refuses without it. Be specific and honest. The
  pipeline is new: what was missing or unclear is what the owner most
  needs to read.

## Looking at images

Pictures cost context: `items/<id>/preview/icons.png` shows every member
enlarged in one image, laid out as the family's grid with each one's
id, axis values and ramps written under it; open it after a build, not
the single sprites. Prefer reading `icon.py`'s drawing, which is the sprite as
text, to looking at all.

## Files outside the item's folder

Besides what the [agent guide](../AGENTS.md#never) allows, the backlog
file `claim` moves. The pull request you never merge is the item's
(branch `item/<id>`).
