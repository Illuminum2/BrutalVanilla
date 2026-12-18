# Feedback: mule

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the second continued from the handover comment on the pull request)
- Rounds: concept 1, model 1, texture 2, animated 11 (notes; the last four were the head's A/B and C/D choices and the one-piece body)

## What worked well

- The handover comment on the draft pull request: it named the open
  choice, the exact `build.py` values (`poll`), the owner's words and
  what had been tried, so the second session went straight to work
  with no searching.
- `status <id>` after the merge of `main` gave the state and the
  `next:` line in one call.
- `notes --options` with `--letters` for a second round (C/D after A/B,
  then 2/1 for the body): the owner chose in one click each time, and
  `--resolve` recorded the diff of each change.
- `joints` confirmed the new head (mane 1 into the skull's back, the
  ears only touching the mane) without opening a picture.

## What did not work

- `preview --model` is ignored for single views and refuses
  `options/*.bbmodel`, so comparing option models needed a throwaway
  script ([mule-preview-model-ignored](mule-preview-model-ignored.md)).
- A five-option multiple choice was refused, with no limit in the guide
  ([mule-question-option-limit](mule-question-option-limit.md)).
- Merging `main` after 380 commits conflicted in four clip notes and a
  feedback file, all from appended sections; each conflict was both
  sides kept, but by hand.
- The first `notes --wait` in a fresh checkout returns at once with the
  page's history (as the skill says); easy to mistake for an answer.

## Tips and tricks

- A notch behind a horse-type head (skull, neck crest and mane as boxes)
  closes best from the mane's side: moving the mane's box up its slot
  so its top end sits behind the skull keeps the face's length. Moving
  the skull back over the crest closes it too but shortens the face
  and reads less like a horse (owner, note 11). The owner took a mix:
  skull 1 back, mane 2 up.
- Build option models from `build.py` with a value in the form's table
  (here `mane_lift`, `one_body`) and a small script that sets it and
  saves to `options/`; the chosen one is then just the table's value.
- Chest and rump as one box: name it `chest` so the texture's belly
  selection (`starts(p, "chest", "rump")`) still finds it.

## Problems found

- `preview --model` ignored for `--view`, `--part` and the plain sheet
  (see the problem file above).
- `docs/mobs/clips/trot.md` now ends with two placeholder lines, "None
  the owner has called good yet." and "None approved yet.", from two
  branches' appends; one should go.
