# Telling and asking the reviewer

`--ask`, `--question`, `--options`, and the page's files. For the agent.

## Telling the reviewer something

`notes <id> --ask "..."` puts a message from the agent at the top of the
page's sidebar, under **From the agent**, newest first with its time, for
the stage the card is in: the hand-over of a stage ("the model is ready;
look at the hump from the side"), what you did and why, an objection's
reason. It is one way: it asks nothing. Write it in the contributor's
language; the messages are kept in `review/messages.json`, which is
never committed. The reviewer goes on with notes or the approval.

## Asking a question

Everything you need the reviewer to answer is a question
on the page, never a question in the conversation or in a `--ask`
message. One question:

```sh
python tools/assets.py notes <id> --question "How long should the tail be?" --header "Tail" --option "Short" "a stub, as a bear's" --option "Long" --recommend 1
```

`--header` is a short label (up to 24 characters) shown over the
question. Each `--option` is a label and an optional one-line
description; give 2 to 4. `--recommend <n>` marks option `n` (1 for the
first); `--multiple` lets the reviewer take several (checkboxes instead
of radio buttons). Without `--option` the question takes a free text.
A choice always offers **Other** with a text field as well, so do not add
an "other" option yourself. With `--ask "..."` in the same command, the
hand-over message goes up with the questions.

Several questions at once (up to four) go in a JSON file, written with
your own file tool into your system's temporary folder (no JSON on the
command line, so the same works in PowerShell, cmd, bash and zsh), and
`notes <id> --questions-file <path>`:

```json
{"questions": [
  {"header": "Ears", "question": "Which ear shapes?", "kind": "multiple",
   "options": [{"label": "Round", "description": "like a brown bear's"},
               {"label": "Pointed", "recommended": true}, "Tufted"]},
  {"header": "Fur", "question": "How shaggy?", "options": ["Short", "Shaggy"]},
  {"header": "Sound", "question": "What should it sound like when it idles?"}
]}
```

`kind` is `single` (one option; the default with options), `multiple`
(any) or `text` (the default without options); an option is a label or
`{"label", "description", "recommended"}`. The file may be UTF-8 or the
UTF-16 Windows PowerShell writes by default. Questions, headers and
options are English, as everything committed (German in `de.json`). One
set of questions is open at a time, kept in `review/questions.json`
(never committed) until the reviewer answers; ask everything you have at
that moment in one set. The answers arrive with `notes <id> --wait` as a
note in `notes.json` that holds the questions and, per question, the
options taken and the written text (`ANSWER:` lines); carry them out and
resolve the note like any other. A note you asked about stays open
while you wait for the answers: `--wait` does not hand it over again
until the questions are answered, so run it right after asking, with
the note unanswered.

What to use when: `--ask` tells, a question asks, and `--options` asks
about two built models that are seen side by side (a question cannot
show a model). Ask a question as soon as you need an answer rather than
guessing, and keep it to what only the reviewer can decide: a taste, a
fact about the animal they know, which of two routes; the numbers you
can measure yourself.

## Offering two options

`notes <id> --options A B [--labels "..." "..."] [--letters N M] --ask "..."`
offers two options: two `.bbmodel` files inside the mob's folder, given
from the repository root or the mob's folder, usually built into the
git-ignored `mobs/<id>/options/`. They are named A and B, or by
`--letters`: two different names of one to three letters or digits, so
that a later round reads "N or M" and is not confused with the earlier
A and B. The question and labels are English (German in `de.json`). One
choice is open at a time, kept in `review/choice.json` (never
committed) until the reviewer answers; the answer is a note in
`notes.json` with the question, both options by their letters and which
was taken, which you carry out and resolve. Offer two options only when the routes really
differ and the choice is a matter of taste (a silhouette decision, two
texture treatments), not for small things, and at most about once per
stage.

## Stopping the page, and measuring

`python tools/assets.py review <id> --stop` stops the mob's running page
(it asks the server through 127.0.0.1, so it works the same on every
system; the port is in `review/server.json`, never committed).
`python tools/assets.py measure <id> [--animation <name>]` prints sizes,
ratios, rotations, foot heights and (for the walk) foot contacts to quote
instead of judging them from images; `--pose <name>` prints a pose's numbers.

## Files of a review

The notes, answers, approvals and evidence numbers live in
`mobs/<id>/review/notes.json` and are committed with the mob. The before
and after pictures are in `mobs/<id>/review/shots/` and are not
committed; a note whose before picture is missing (written on another
computer) can only be answered with `--force`.
