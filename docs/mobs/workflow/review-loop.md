# The review loop

How each stage is shown, asked about, changed and approved.

## 3. Show it, ask, change, answer

#### Starting the page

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
the page works for the reviewer: [review](../../review.md#the-review-page).

#### Language

Everything committed is English: the card,
`behaviour.md`, scripts, notes and answers in `review/notes.json`, commit
messages and pull request text. The contributor's language is the one
selected on the page: every `notes` command and `review` starts with
`REVIEWER'S LANGUAGE: ...`; write everything they read in that language
only, and switch when it changes
([language](../../../AGENTS.md#language)). While it is German, keep `mobs/<id>/review/de.json` (never
committed) current with German for the texts the page shows, including
your answers. Notes may be written in any language: for each note that
is not in English, store an English text with `python tools/assets.py
notes <id> --english <n> --text "..."` before you commit
([review](../../review/german.md#german)).

#### The loop of every stage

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
   with `--questions-file` ([questions](../../review/answering-questions.md#questions)). `--wait`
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
   one at a time ([looking at images](../../../mobs/AGENTS.md#looking-at-images)).

   Change what each note asks, build, measure it, and answer each note
   with what changed, in numbers:

   ```sh
   python tools/assets.py notes <id> --resolve 3 --reply "snout 4 -> 3 texels long; head/body length 0.50 -> 0.45"
   ```

   For a note on a point of the model, this renders the reviewer's view
   again and refuses if nothing changed around the point; `--force` answers
   a note that needs no visible change there
   ([review](../../review.md#the-review-page)). The reviewer sees before and
   after side by side and accepts the note, adds further instructions to
   it, or asks you to revert it. Further instructions come back in the
   same note with its whole history: carry out the latest and resolve
   again. A revert request names the diff of what you changed for that
   answer: undo that part, keep what later notes built on it, build, and
   resolve with the numbers back where they were.

   A note in words without art vocabulary ("flat", "heavier") is read
   with [the vocabulary](../../vocabulary.md). A change that is unrealistic
   for the animal, or would clearly break the style guide, the animal's
   recognisability or the rig, gets one objection before it is built,
   with the reason and an alternative; if the contributor still wants
   it, it is done and recorded
   ([objections](../../../mobs/AGENTS.md#notes-and-objections)).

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
   ([review](../../review/answering-questions.md#two-options)). A choice that needs no two built
   models is a question instead.

5. On the approval, push the stage so the owner can look early in the
   draft pull request, then start the next stage:

   ```sh
   git add mobs/<id> feedback
   git commit -m "<id>: model"
   git push
   ```

   `feedback` holds the problems you wrote down during the stage
   ([agent feedback](../../../feedback/README.md)); the feedback note about the
   whole mob comes later, right before `ship`. Then set `stage` in the card to the next stage; the
   page, which waits after the approval, switches to it by itself.
