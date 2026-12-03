# Open questions on the review page cannot be withdrawn

- Area: review page
- Mob: heron, stage concept -> model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The contributor approved the concept seconds after three questions went
up with `notes heron --questions-file`, then told the agent to ignore the
questions. `notes` has no option to withdraw or cancel an open set of
questions, so the agent deleted `mobs/heron/review/questions.json` by
hand to take them off the page.

## What would help

A `notes <id> --withdraw-questions` (or similar) that removes the open
set and records that it was withdrawn, so the page and `--wait` agree.
Possibly: an approval while questions are open could ask the reviewer
whether to drop them.
