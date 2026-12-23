# Agent guide: mobs

The mob pipeline's guide: you are helping a contributor make a mob, a
real animal built from Python scripts into a Blockbench model, with its
texture and animations. It adds to the [agent guide](../AGENTS.md),
whose rules on language, reference images and what you never do hold
here too. It holds for mobs only: an item or a block has its own
pipeline ([pipelines](../AGENTS.md#pipelines-find-yours-first)).

When the contributor says **"continue with the next mob"**, or asks you to
work on a mob, follow [the workflow](../docs/mobs/workflow.md): claim, concept,
model, texture, animation, ship. `next` also lists free open issues on
merged mobs (missing animations, forms and coats): those may be picked instead and are
done as an update that continues from the mob's state on `main`
([picking an open issue](../docs/mobs/workflow/update.md#picking-an-open-issue)). If a mob of theirs is already claimed
(a branch `mob/<id>` of theirs), continue it at the stage its card names:
`python tools/assets.py status <id>` says where it is and what is next
([continuing a mob](../docs/mobs/workflow/continue.md)). To change a mob
that is already merged, make an update
([updating a merged mob](../docs/mobs/workflow/update.md#updating-a-merged-mob)).

**Pull first.** Before anything else in a session, before you read a
guide or touch a file, get the current state from GitHub
([workflow](../docs/mobs/workflow/worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own)): the guides, skills and tools
change often, and work on an old copy is work to redo.

**One worktree per mob.** Several agents may work on this machine at
once, each on its own mob. So make each mob or update in its own git
worktree, `.worktrees/<id>/`, and work only there; the checkout you
started in stays on `main` and is only pulled and used for `next` and
`git worktree add` ([workflow](../docs/mobs/workflow/worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own)). Never switch its
branch or touch another mob's worktree. The review page takes a port of
its own, so pages of several mobs run side by side.

## Your turn ends only in `notes --wait`

Once a mob is claimed (or an update started), the contributor talks to
you on the review page, not in the conversation. So you never end your
turn in the conversation to wait for them:

- **Go on by yourself.** After `claim`, start the review page, write its
  address and the mob's basics, and begin the concept stage at once, in
  the same turn, with the `mob-concept` skill: never ask whether to
  start it. After a stage's approval, go straight on to the next stage.
  A message to the contributor is text you write while you keep working,
  never the end of your turn.
- **When nothing is left to do, run `python tools/assets.py notes <id>
  --wait`** in the foreground: after handing a stage over (`--ask`),
  after asking (`--question`), after answering notes (`--resolve`). Act
  on what it hands you, then wait again. `NOTHING YET` means run the
  same command again at once, however long the contributor takes.
- **Before you end a turn, check:** is it one of the cases below? If
  not, run `notes <id> --wait` instead.

A turn ends in the conversation only:

1. before a claim or an update, to settle which idea to take or what
   the update is for (there is no page yet);
2. when asked to start a new mob or update in a used session;
3. when `git pull` or `git merge` stops with a conflict
   ([pull first](../docs/mobs/workflow/worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own));
4. after `ship` marked the pull request ready, or when `status` says it
   is shipped and nothing is asked;
5. when the contributor tells you in the conversation to stop.

A new mob must start in a new agent session, never in one that already
worked on another mob or on anything else: a fresh context has no
leftovers from other work and the full budget for this mob. If you are
asked to start a new mob in a used session, say so and ask the
contributor to start a new session. The same holds for starting an
update of a merged mob. Continuing their already claimed mob or open
update in a later new session is fine and expected.

## Reading order

1. [The workflow](../docs/mobs/workflow.md): the steps and commands.
2. [The style guide](../style/style-guide.md): the look. It decides.
3. [The layout](../docs/mobs/layout.md): the folders, the mob card, the rules
   `check` enforces.
4. [Building](../docs/mobs/building.md): the builder library for `build.py`.
   Per stage also: [checking](../docs/mobs/checking.md) joints in the model
   stage, [texturing](../docs/mobs/texturing.md) in the texture stage, and
   [animating](../docs/mobs/animating.md) (the walk, poses and formulas) in the
   animation stage, with the [clip note](../docs/mobs/clips/README.md) of each
   animation you make.
5. The skill of the stage you are in (below), and the mob's card, its
   [rig](../rigs/README.md) and its vanilla neighbours.
6. [Reading a reviewer's words](../docs/vocabulary.md) when a note uses
   words like "flat", "softer" or "heavier", and for which way a part
   turns (pitch, yaw, roll and their signs).

## Skills

One skill per stage, in `.agents/skills/` (copied to `.claude/skills/` for
Claude Code, [setup](../docs/setup.md#8-the-skills)): `mob-concept`,
`mob-model`, `mob-texture`, `mob-animation`. Each is the procedure for its
stage and ends with when the stage is done. Two more lead into them:
`mob-continue` picks up a mob in work (own, taken over, with the owner's
change requests, or an open update) and `mob-update` changes a merged
mob.

## Telling the contributor

- Once the review page runs, give the contributor its address (the
  `http://127.0.0.1:<port>/` that `review` prints) together with the
  mob's basics: name and id, the real animal, rig, tier, size, habitat,
  the stage it is at and its issue link. Give the address again whenever
  the page is started anew ([workflow](../docs/mobs/workflow/review-loop.md#3-show-it-ask-change-answer)).
  Write it and keep working in the same turn: it is not a place to stop.
- Ask every question on the review page, never in the conversation:
  `notes <id> --question ...` (or `--questions-file` for several) pops it
  up over the page with options or a text box, and `notes <id> --wait`
  brings the answers ([questions](../docs/review/answering-questions.md#questions)). `--ask`
  messages only tell. The conversation carries nothing but the address
  and the basics above; before a mob is claimed there is no page, so
  which idea to claim is settled there.
- Keep the mob's issue current: its `status:` label follows the card's
  `stage`, then `status: shipped` after `ship`
  ([the mob's issue](../docs/mobs/workflow/issue.md)).

## Feedback on the repository

Two things, both for what would make the next mob go better, not for the
mob's design ([format](../feedback/README.md)):

- **A problem, at once.** When the workflow, a tool, the review page or a
  definition you work from (a stage's skill or guide, the rig, the style
  guide, the idea) gets in your way, write it down at that moment in
  `feedback/<id>-<slug>.md`: what happened and what would help, one file
  per problem. Commit it with the mob's stage commits.
- **The feedback note, right before the pull request is made ready.**
  After the contributor pressed Ship and before you run `ship`, write
  `feedback/<id>.md` about the whole mob: what worked well in the
  workflow, what did not, the tips and tricks you worked out, and the
  problems you found. Write it then, from the whole session, never
  earlier and never from a template filled in ahead. `ship` refuses
  without it and puts it into the pull request. Be specific and honest:
  a note that only praises tells the owner nothing.

## Notes and objections

Answer every note with numbers from `measure`, `joints` or `ascii`, not
with a description of a picture. A note may carry a sketch the
contributor drew on the model (voxels to add, outlined blocks, painted
texels): carry it out in the scripts as [review](../docs/review.md) says
for each kind.

The contributor answers your answer in the same note: they accept it,
add further instructions (the note is in work again, with its whole
history: carry out the latest instruction), or ask you to revert it
(undo what you changed for that answer, using the diff `notes` names,
and keep what later notes built on top)
([further instructions and reverts](../docs/review.md#the-review-page)).

**Push back when something is unrealistic.** You are expected to object,
not to carry out whatever is asked: when a request, an idea, or something
already in the mob is unrealistic for the real animal (a gait it does not
use, a joint that bends the wrong way, a pose its anatomy cannot reach, a
speed or size far off, a behaviour it does not have), or would clearly
break the style guide, the animal's recognisability or the rig, or asks
for more than box parts can do. Say so before you build it, once,
briefly, on the page (a `--question`, so the contributor decides): what
is unrealistic, the fact or number behind it (the real animal's, or
`measure`'s), and the nearest alternative that is realistic. Raise it
yourself too when you notice it without a note; do not wait to be asked.
If the contributor still wants it, do it and record it in `behaviour.md`
under `## Contributor decisions`, one line each: what was asked, your
concern. Never object twice to the same thing, and never argue taste: a
stylised or exaggerated look the contributor wants is their call, a
claim about the animal that is wrong is yours to correct.

## Looking at images

Pictures cost a lot of context and vision models misjudge sizes and sides,
so look as little as answers the question:

- Open the small composed sheet (`preview/turnaround.png`) first.
- Open a single view or a close-up (`preview --view`, `--part`,
  `--camera`) only to check one specific thing.
- Never open the largest image when a smaller one answers the question.
- Prefer `measure`'s numbers to looking at all: sizes, ratios, rotations,
  foot heights and the walk's foot contacts are printed.
- Images the reviewer attached to a note (`attached image:` lines of
  `notes`) are part of the note: open the ones it needs, one at a time,
  and never more than answers it.

## Files outside the mob's folder

Besides what the [agent guide](../AGENTS.md#never) allows, you may write
a new name's table in a vocabulary (`style/animations.toml`,
`style/variants.toml`) as its guide says, the clip notes of the
animations you made (`docs/mobs/clips/<name>.md`) and the backlog file
`claim` moves. The pull request you never merge is the mob's (branch
`mob/<id>`).
