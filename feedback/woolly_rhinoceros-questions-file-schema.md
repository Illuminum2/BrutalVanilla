# The `--questions-file` format is only in the `--help` text

- Area: tooling
- Mob: woolly_rhinoceros, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

docs/review.md#questions describes what the reviewer sees but not the
file's JSON. A list of questions with `multiSelect` was refused twice:
first `write {"questions": [...]}`, then `question 1: unknown key(s)
multiSelect`. The keys (`kind: single|multiple|text`, `recommended` per
option) are only in `notes --help`.

## What would help

A short example file in docs/review.md#questions, with `kind` and
`recommended`.
