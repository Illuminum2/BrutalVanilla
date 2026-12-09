# notes --wait cannot wait for answers while the note that raised the question is open

- Area: review page
- Mob: western_capercaillie, stage animated (a change to the shipped model)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Note #16 could not be carried out without the reviewer's choice, so I
asked two questions with `--questions-file`. `notes capercaillie --wait`
then returned `ARRIVED` at once on every call, because #16 was still open,
so it never waited for the answers. The only way to wait was to resolve
#16 before doing the work, with a reply saying the change was pending.

## What would help

A way to mark a note as waiting for the open questions (for example
`--resolve N --pending` or `--wait --after-questions`), so `--wait` blocks
until the answers come, or a line in review.md saying to resolve such a
note with a "pending the questions" reply.
