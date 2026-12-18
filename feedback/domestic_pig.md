# Feedback: domestic_pig

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2
- Rounds: concept 1, model 0, texture 2, animated 2 (one in the variants step)

## What worked well

- `status <id>` from the worktree named exactly where the mob stood in the
  second session ("the animated stage is approved: build the forms and
  coats"), so picking it up took one command.
- One `build.py` with a `BODY` table per form (sow, boar, piglet) and one
  `texture.paint(form=, coat=)` made the two forms and three coats from
  the same rules; a fix to the main model (the neck) reached all three
  models with one rebuild each.
- `preview --camera ... --model <file>:<coat>` gave a quick look at every
  form and coat before handing the variants step over.
- The note's `re-render:` line reproduced the reviewer's graze frame
  exactly, and `build --compare` confirmed the neck left every other
  cube's texels as they were.

## What did not work

- The gap between skull and torso at the graze's -30 head pitch was not
  caught by any check: the joint is closed at rest and `check` looks at
  the rest pose, so the reviewer found it in the animation. A check of
  the head joint at each animation's extreme poses would have caught it.
- `git merge origin/main` conflicted twice on append-only files
  (`style/palettes/README.md` and the shared
  `feedback/alpine_ibex-refs-rate-limit-message.md`), as every mob that
  adds a ramp or a line there will.
- `check` on a mob with two forms and three coats ran for several
  minutes, long enough that the first build/check had to run in the
  background while the review page was started.

## Tips and tricks

- A head that pitches about a pivot inside the torso's front opens a
  wedge behind the skull's top edge: at -30 the top-back corner of an
  8x7x5 skull moved 1.9 texels forward. A neck box on the head part,
  `attach(skull, "back", align=["top"])`, two texels narrower and one
  lower than the skull and 3 deep, sits hidden in the torso at rest and
  fills the wedge when the head dips or lifts. Build it from the start
  for any grazing or rooting quadruped.
- Resolve the append-only merge conflicts by keeping both sides (main's
  lines first in tables, then this mob's line).

## Problems found

- A note answered by changing a ramp records no diff for a revert
  ([domestic_pig-ramp-change-not-recorded.md](domestic_pig-ramp-change-not-recorded.md)).
- A rework of a vanilla mob has no entry in the style guide's Exceptions
  table ([domestic_pig-rework-exception-not-listed.md](domestic_pig-rework-exception-not-listed.md)).
- Nothing in the pipeline says how a rideable mob's saddle layer is made
  ([domestic_pig-saddle-layer-undefined.md](domestic_pig-saddle-layer-undefined.md)).
