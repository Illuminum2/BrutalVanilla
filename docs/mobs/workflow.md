# The mob workflow

How one mob goes from a backlog idea to a pull request the project owner
approves. This page is the process; the other guides link here. A
contributor starts it by telling their coding agent in this repository
"continue with the next mob"; the agent follows the steps below and asks
the contributor along the way. Doing it by hand works the same way.

**A new mob starts in a new agent session.** Claiming and starting a mob
must happen in a fresh session, never in one that already worked on
another mob or on anything else, so the agent has no leftovers from other
work and its full context budget for this mob. Asked to start a new mob
in a used session, the agent says so and asks the contributor to start a
new session. Continuing a mob the contributor already claimed, in a later
new session, is fine and expected ([continuing a mob](#continuing-a-mob)).
An update of a merged mob starts in a new session too
([updating a merged mob](#updating-a-merged-mob)).

The ground rule: trust code, the command line, what you know of the animal
and arithmetic over judging pictures. Sizes, ratios, angles and foot
travel come from the tools as numbers.

Commands run at the repository root with the virtual environment active
([setup](../setup.md)). `<id>` is the mob's id, `snake_case`.

## The mob's issue

Every mob has a GitHub issue labelled `mob` and titled `<Name> (<id>)`,
and every mob issue has its idea file: the owner adds a mob with the
**Mob (owner)** issue form, and an Action writes `backlog/<id>.md` from
it ([backlog](../../backlog/README.md)). The idea links the issue (`Issue:`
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
closes it ([picking an open issue](#picking-an-open-issue)).

## 0. Pull first, in a worktree of the mob's own

Every session starts by pulling, before anything is read or changed: the
guides, skills and tools on `main` change often.

**Each mob is made in a git worktree of its own**, `.worktrees/<id>/`
inside the repository (git-ignored): its own folder with its own branch,
files and review page, so several agents can work on different mobs on
the same machine at the same time. The checkout you cloned, the *main
checkout*, stays on `main`: there you pull, run `next`, and add or
remove worktrees, nothing else. Never switch its branch, and never
change another mob's worktree. Inside a worktree, run every command
from its root (`cd .worktrees/<id>`) with the main checkout's virtual
environment active, or call it by path (`../../.venv/bin/python`, on
Windows `..\..\.venv\Scripts\python`).

```sh
git status --short                     # in the main checkout: must be empty
git switch main                        # only if it is not on main
git pull
```

- **A new mob, or an update of a merged one:** make its worktree from
  the current `main`, go into it, then claim (step 1) or start the update
  ([updating a merged mob](#updating-a-merged-mob)) there:

  ```sh
  git worktree add --detach .worktrees/<id> origin/main
  cd .worktrees/<id>
  ```

- **Continuing a claimed mob or an open update:** go into its worktree
  (`cd .worktrees/<id>`) if it exists, or make one on the mob's branch
  (`mob/<id>`, or `update/<id>-<n>`; `status <id>` names it) with
  `git worktree add .worktrees/<id> <branch>`. Then `git pull` there, so
  you have what was pushed from another computer or session. Then take in
  the current tools and guides: `git merge origin/main`. If it says
  "Already up to date", go on. If it merged, read what changed in the
  guides and skills you use (`git diff HEAD@{1} --stat -- docs .agents
  AGENTS.md mobs/AGENTS.md`) before you go on, run `build <id>` and `check <id>` once,
  and push. If it stops with a conflict, or `git pull` refuses because of
  uncommitted changes, do not resolve it by guessing and never discard
  work: `git merge --abort`, tell the contributor what conflicts, and
  wait for their word.

Pull again before `ship`, and whenever the contributor says something
changed on GitHub.

Once the mob's pull request is merged or closed, remove its worktree
from the main checkout: `git worktree remove .worktrees/<id>` (its
reference images go with it; they were never committed).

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
[picking an open issue](#picking-an-open-issue)), then the backlog's
ideas. Either may be taken; an issue is a smaller piece of work.

`next` fetches the remote and lists the ideas in [backlog/](../../backlog/README.md)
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
([your turn ends only in `notes --wait`](../../AGENTS.md#your-turn-ends-only-in-notes---wait)).

**Which idea.** If the contributor named a mob, claim that one. Otherwise
show them `next`'s list in a line or two and let them pick; if they say
"any" or do not care, take the first. Never claim more than one at a time.

One pull request holds one mob, from the claim to the end. Contributors
have write access, so the branch lives in this repository, not a fork. To
give up an idea, close the pull request, delete the branch, and set its
issue back to `status: free` with no assignee; it is free again.

## 2. The stages

A mob passes four stages in order. Set `stage` in the card when a stage
starts. Each has a skill with the procedure an agent follows
([skills](../../AGENTS.md#skills)).

| Stage | Skill | Adds to `mobs/<id>/` |
|---|---|---|
| `concept` | `mob-concept` | `behaviour.md`; `[animations]`, `[forms]` and `[coats]` in the card; reference images in `refs/` (never committed) |
| `model` | `mob-model` | `build.py`, `<id>.bbmodel`, `preview/turnaround.png` |
| `texture` | `mob-texture` | `texture.py` (called by `build.py`), `palettes` in the card, a new ramp in `style/palettes/` if needed |
| `animated` | `mob-animation` | the animations in `build.py`, written into the `.bbmodel`; then the forms, `<id>_<form>.bbmodel` each, and the coats, textures in every model |

The files and the card are described in [the layout](layout.md); the
builder in [building](building.md). Blockbench is optional: for looking at
the model and for hand edits. A model edited by hand in Blockbench no
longer matches its `build.py`; set `source = "blockbench"` in the card
([the card](../reference/mob/mob-toml.md)) and keep editing it there.

## 3. Show it, ask, change, answer

Start the review page as soon as the mob is claimed:

```sh
python tools/assets.py review <id>       # keep it running; it prints http://127.0.0.1:<port>/
```

The port is the mob's own, from the dynamic range 49152 to 65535: the
same at every start, so the address keeps working, and different for
each mob, so pages of mobs in other worktrees run beside it (when it is
taken, `review` takes another free port of that range: give the address
it prints).

Run it in the background, then tell the contributor, in one short
message that you write while you go on working (never the end of your
turn): the address it printed (`http://127.0.0.1:<port>/`; the port can
differ from the default) and the mob's basics: its name and id, the real
animal, rig, tier, size and habitat from the card, the stage it is at,
and its issue link. Give the address again whenever the page is started
anew, since the port may change. In the
concept stage it shows a summary of the card and `behaviour.md` and the
reference images; it shows the model by itself once `build` first writes
`<id>.bbmodel`, and every later build, without a restart. When you set
the card's next `stage`, the page switches to that stage by itself. How
the page works for the reviewer: [review](../review.md#the-review-page).

**Language.** Everything committed is English: the card,
`behaviour.md`, scripts, notes and answers in `review/notes.json`, commit
messages and pull request text. The contributor's language is the one
selected on the page: every `notes` command and `review` starts with
`REVIEWER'S LANGUAGE: ...`; write everything they read in that language
only, and switch when it changes
([language](../../AGENTS.md#language)). While it is German, keep `mobs/<id>/review/de.json` (never
committed) current with German for the texts the page shows, including
your answers. Notes may be written in any language: for each note that
is not in English, store an English text with `python tools/assets.py
notes <id> --english <n> --text "..."` before you commit
([review](../review.md#german)).

Every stage then runs the same loop:

1. Work on the stage, then make the files current:

   ```sh
   python tools/assets.py build <id>
   python tools/assets.py preview <id>
   python tools/assets.py check <id>     # after preview: it checks the turnaround is fresh
   ```

2. Hand the stage over on the page, then wait for the page right away:

   ```sh
   python tools/assets.py notes <id> --ask "The model is ready. Look at the hump from the side."
   python tools/assets.py notes <id> --question "How high should the hump be?" --header "Hump" --option "As it is" --option "A texel higher"
   python tools/assets.py notes <id> --wait
   ```

   `--ask` shows the message at the top of the page, in the
   contributor's language; it only tells. Everything you need answered
   is a question: `--question` pops up over the page for the reviewer to
   answer with radio buttons, checkboxes or text, or up to four at once
   with `--questions-file` ([questions](../review.md#questions)). `--wait`
   returns at once while a note is open, and otherwise within a second of
   a note, an approval, Ship, a reopened stage or its confirm; it prints
   `ARRIVED:` with every open note and what happened since the last wait.
   After 90 seconds it prints `NOTHING YET` (exit code 3): run the same
   command again at once. Only while it blocks does the page say the
   agent is waiting and let the reviewer approve, ship or reopen; at every
   other moment it says the agent is working. So run it in the foreground
   and only when nothing is left to do: never in the background, and
   never as a quick check while working (`notes <id>` reads the notes).

   **Keep waiting on the page; do not end your turn to wait.** Your
   turn ends in `notes <id> --wait`, never in the conversation: whenever
   you are about to stop, run the wait instead. Act on
   each note or set of answers (step 3), resolve it, then run
   `notes <id> --wait` again, until the approval comes; then go straight
   on to step 5 and the next stage. **Ask only on the page, never in the
   conversation**: put each question up with `--question` (or
   `--questions-file`) and wait again, however long the contributor
   takes. The conversation carries only the page's address and the
   mob's basics, when the page starts.

3. For notes, read them all and see the reviewer's exact view:

   ```sh
   python tools/assets.py notes <id>             # each open note, with a preview --camera command for its view
   python tools/assets.py notes <id> --render    # those views with the clicked point, in preview/work/
   ```

   A note may carry images from the reviewer (`attached image:` lines,
   in the git-ignored `review/attachments/`): open the ones it needs,
   one at a time ([looking at images](../../AGENTS.md#looking-at-images)).

   Change what each note asks, build, measure it, and answer each note
   with what changed, in numbers:

   ```sh
   python tools/assets.py notes <id> --resolve 3 --reply "snout 4 -> 3 texels long; head/body length 0.50 -> 0.45"
   ```

   For a note on a point of the model, this renders the reviewer's view
   again and refuses if nothing changed around the point; `--force` answers
   a note that needs no visible change there
   ([review](../review.md#the-review-page)). The reviewer sees before and
   after side by side and accepts the note, adds further instructions to
   it, or asks you to revert it. Further instructions come back in the
   same note with its whole history: carry out the latest and resolve
   again. A revert request names the diff of what you changed for that
   answer: undo that part, keep what later notes built on it, build, and
   resolve with the numbers back where they were.

   A note in words without art vocabulary ("flat", "heavier") is read
   with [the vocabulary](../vocabulary.md). A change that is unrealistic
   for the animal, or would clearly break the style guide, the animal's
   recognisability or the rig, gets one objection before it is built,
   with the reason and an alternative; if the contributor still wants
   it, it is done and recorded
   ([objections](../../AGENTS.md#notes-and-objections)).

   Then go back to step 1 (or, if nothing needs building, straight to
   the wait in step 2).

4. After about three rounds on the same point without getting closer, stop
   changing things and ask plainly: say what you tried, with the numbers,
   and offer two or three concrete options (a `--question` with an
   `--option` each, then wait).

   **Two options.** When there are two genuinely different routes and the
   choice is a matter of taste the contributor should make (a silhouette
   decision, two texture treatments), build both into the mob's
   git-ignored `options/` folder and offer them side by side:
   `notes <id> --options mobs/<id>/options/a.bbmodel
   mobs/<id>/options/b.bbmodel --labels "low hump" "high hump" --ask
   "Which hump?"` (the question and labels in English; a second round
   names its options anew, `--letters N M`). The reviewer
   takes A, B or neither, with an optional note; `--wait` brings the
   answer as a note, which you carry out in `build.py` and resolve. Not
   for small things, and at most about once per stage
   ([review](../review.md#two-options)). A choice that needs no two built
   models is a question instead.

5. On the approval, push the stage so the owner can look early in the
   draft pull request, then start the next stage:

   ```sh
   git add mobs/<id> feedback
   git commit -m "<id>: model"
   git push
   ```

   `feedback` holds the problems you wrote down during the stage
   ([agent feedback](../../feedback/README.md)); the feedback note about the
   whole mob comes later, right before `ship`. Then set `stage` in the card to the next stage; the
   page, which waits after the approval, switches to it by itself.

### The variants step

Forms and coats ([forms and coats](layout.md#forms-and-coats)) come after
the main mob is finished, all in one step. With `[forms]` or `[coats]`
in the card, the animation stage ends with **Approve animated** instead
of Ship. The card stays at `stage = "animated"`; the agent then makes
them all at once with the same `build.py`:

- each form with `build(form=...)`, written by `build <id> --form <name>`:
  a body of its own where sex or age shows (no antlers, longer horns),
  the rig's parts and the main model's animations;
- each coat as a texture in every model ([building](../reference/mob/forms-and-coats.md#coats)):
  mostly other ramps and markings, and the parts only that coat shows;
  then `build <id>` and each form are built again.

An animal with a species name of its own is a mob of its own, not a
form or a coat ([a variant or a mob of its own](layout.md#forms-and-coats)). The agent hands all forms and coats over once and waits;
the page's **Variants** tab picks a form and a coat in two dropdowns and
shows the main model in a corner for reference. Notes on a form or coat
are answered as any note. **Ship** then approves them and covers the
main model and the forms and coats together; `check` checks each form
like the main model and every model for every coat, and `ship` refuses
while one is missing. A card with the old `[variants]` does the same
with `build <id> --variant <name>`.

Approving a stage on the page is the contributor saying they are happy to
go on. It does not approve the mob: only the project owner's approval in
the pull request does ([review](../review.md#approval)).

### Taking an approval back

An approval or Ship is the contributor's decision that a stage is done.
If, before you move on, you find a problem with that stage or must work
on it again (a check that fails, a joint you notice while committing, an
approval pressed before the last change was looked at), take it back:

```sh
python tools/assets.py notes <id> --withdraw "The legs float a texel above the ground"
```

The reason is in English and is shown on the page (add its German to
`de.json` if the contributor reads German). The stage is in work again:
fix it, hand it over and wait for the approval as before. Only the
latest decision can be taken back, and only before you moved on: an
approval until you set the card's next `stage` (in the animation stage
with forms or coats, until you build one), Ship until `ship` committed
it. After that the approval stands; to change that stage, ask the
contributor on the page (`--question`) to reopen it.

### Back to an earlier stage

Two ways lead back, at any time:

- **A note on an earlier stage's tab** is a small fix. Make it with that
  stage's skill, without changing the card's `stage`; rebuild, and answer
  it as any note. Nothing is approved again.
- **A reopened stage** ("reopened: stage 'model' - ..." from `notes`) is
  a detour: that stage is in work again while the later approvals and
  Ship stand. Keep the card's `stage`. Make the change with that stage's
  skill, then rebuild so the later stages are regenerated by their
  scripts, and check them yourself: `build <id> --compare` after a model
  change, `measure <id> --animation walk` after a change to the legs or
  body, `preview` and `check`. Hand it over on the page once; the
  reviewer's single confirm returns the mob to the stage it was at.
  If it was shipped, commit and push to the same branch; the pull request
  updates and needs no new Ship.

A model change repaints the texture by itself, since `texture.py` paints
by position on the model. When only the geometry changed, do not retune
the texture's rules: rebuild with `build <id> --compare`, which gives
per cube the share of texels left as they were and the cubes whose size
changed, and look at those cubes only.

If the mob was shipped and the page stopped, and the contributor asks to
change it: continue it ([continuing a mob](#continuing-a-mob)), start the
page again and go on as above. Once it is merged, a change is an update
([updating a merged mob](#updating-a-merged-mob)).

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
`feedback/<id>.md` ([format](../../feedback/README.md#the-feedback-note)):
what worked well in the workflow, what did not, the tips and tricks you
worked out, and the problems you found, from the whole mob. It goes into
the pull request with the mob, where the owner reads it.

`ship` refuses while `check` reports a problem, while a note or a revert request is open,
when the notes file has no Ship from the page, while a reopened stage
waits for the contributor's confirm, or while the feedback note is
missing or has an empty section. Otherwise it commits the
mob's folder (and new ramps, the feedback note and the mob's `feedback/<id>-*.md`), pushes the branch and marks the pull request
ready with `gh`, or tells you to mark it ready on GitHub. Set the mob's
issue to `status: shipped` ([the mob's issue](#the-mobs-issue)). If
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

The owner reviews the pull request ([review](../review.md)). Changes they
ask for are made on the same branch, with the same loop; their approval
is recorded, and the owner merges the pull request on GitHub. Nobody
else merges a new mob's pull request: an agent never merges, approves or
auto-merges it, even when asked to ([never](../../AGENTS.md#never)). After
`ship` the agent's part is done.

## Continuing a mob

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
[step 0](#0-pull-first-in-a-worktree-of-the-mobs-own), run `status` again, start the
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
([back to an earlier stage](#back-to-an-earlier-stage)). The reference
images were never committed: gather them again (`mob-concept`) when the
stage needs them.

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

## Bulk updates

For one fix across several merged mobs, follow the
[shared work rules](../../CONTRIBUTING.md#shared-work). Start one branch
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
one (a detour, [back to an earlier stage](#back-to-an-earlier-stage)).
Change `build.py` or `texture.py` with the stage's skill, rebuild so the
later stages are regenerated, measure, and answer each note in numbers.
When the reason says what to change, make that first and hand it over
with `--ask`. Keep to what the update is for: the rest of the mob was
approved.

When the contributor presses Ship, run `preview`, `check` and `ship` as
in [step 4](#4-ship). On the update's branch, `ship` commits "Ship the
update of <id>", pushes and marks the pull request ready. In the same
pull request, remove the `[approved]` dates of every changed stage and
the stages after it ([approval](../review.md#approval)), and add to the
mob's feedback note `feedback/<id>.md` a line under each heading that
starts with `Update <n>:`. Then it is reviewed like a mob's pull
request.

## Picking an open issue

An open issue labelled `animations` or `variants` asks for a change to a
merged mob: the animations its rig wants and one or two of its own, or
its forms and coats ([forms and coats](layout.md#forms-and-coats)). Anyone may pick a free one. It is done as an update:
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
[animation vocabulary](animating.md#the-vocabulary) and the
[variant vocabulary](../../style/variants.toml). One mob has one open update
at a time, so with both kinds of issue open one update may take both:
pick one with `--issue` and add `Closes #<other>` to the pull request. A later session
continues it like any open update ([continuing a mob](#continuing-a-mob)).
When it is shipped, set the issue to `status: shipped`. To give it up,
close the pull request, delete the branch, and set the issue back to
`status: free` with no assignee.

A mob that is not merged yet gets no such issue: the owner asks for the
same in its pull request ([the owner's change requests](#the-owners-change-requests)).
