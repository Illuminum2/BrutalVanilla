# Answering notes

How to resolve a note, act on a further round and wait. For the agent.

## Answering a note

For a note on a point, `--resolve` renders the note's view again from the
current model and compares it with the view the reviewer saw. It records
how many pixels changed in the whole view and in the 64 x 64 pixel square
centred on the clicked point, and refuses when nothing in that square
changed. For a note on several points it records a square per point and
refuses only when none of them changed; check the others yourself in
the numbers it prints. A note answered without a visible change at its point (a walk
speed, a remark about something elsewhere) takes `--force`; the answer is
then marked as not verified. A change is not proof the note is answered
well: a change elsewhere that moves the framing changes the square too.
The reviewer judges the before and after. Other notes resolve with the
answer alone.

## Further instructions and reverts

A note is a thread of rounds:
the note, your answer, then perhaps further instructions and your next
answer, in the same note. `notes` prints it oldest first and marks the
one to act on:

- `round K, further instructions` with `>>> the current instruction, not
  answered yet`: read the whole thread, since it says what was tried, and
  carry out the latest instruction. Change, build, measure, then
  `--resolve <n> --reply "..."` as for any note; for a note on a point
  the before picture is the previous round's after. A text not in English
  gets its English with `--english <n> --text "..."` (the latest round by
  default, `--round <k>` for another).
- `round K, REVERT REQUESTED: undo what you changed for round J`, with
  the reviewer's reason: undo that change in the scripts. `your change
  then: diff: mobs/<id>/review/changes/<hash>.diff` is what you changed
  in the mob's source files for that answer, recorded when you resolved
  it (never committed). Read it and take out this note's part by hand;
  do not apply it backwards blindly. "changed together with #4" means one
  build answered several notes and the diff holds them all, and whatever
  later notes changed on top stays. Without a diff (an older answer,
  another computer, a hand-made model) the reply of that round says what
  was changed. Build, check that the numbers are back where they were
  (`measure`), then `--resolve <n> --reply "..."` with them ("tail 8 ->
  10 texels, as before note 2"): the note closes as reverted. A revert
  request is an open note: `--wait` returns for it and `ship` refuses
  while one is open.

Resolve one note, or the notes of one build, and then wait again: the
recorded diffs are cut at each wait, so answering across several builds
without waiting blurs which change belongs to which note.

## Waiting for the reviewer

Only the reviewer deletes or accepts notes, adds instructions and asks
for a revert. `notes <id> --wait`
returns at once while a note is open (new, reopened or not answered
yet), and otherwise within a second of a new note, an approval, Ship, a
reopened stage or its confirm. It prints `ARRIVED:` with every open note,
what happened since the last wait, and where the mob stands. After 90
seconds (`--timeout <minutes>`; agent shells stop a command after two
minutes) it prints `NOTHING YET` and exits with code 3: run the same
command again at once. Only while it blocks with nothing to hand over
does the page say **The agent is waiting for you** and offer the
approval, Ship, Reopen and the confirm; otherwise it says **The agent is
working**, with what the last wait handed over. So run it in the
foreground and only when nothing is left to do, never in the background
or as a check while working (`notes <id>` reads the notes). `--wait`
touches `review/waiting` while it listens and writes
`review/handling.json`, both never committed. A wait that ran its full
time leaves `review/waiting` counting for 15 seconds, the time to run it
again; one stopped by the shell removes it, and one killed outright stops
counting after 3 seconds.
