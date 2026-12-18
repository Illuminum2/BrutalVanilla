# `--questions-file` refuses a multiple choice with five options; the guide gives no limit

- Area: tooling, guide
- Mob: mule, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

A coats question with five checkbox options was refused with "a
multiple choice has 2 to 4 options (an 'Other' text is always offered
besides), not 5". `docs/review.md#questions` and `notes --help` say
nothing of a limit, so the question had to be cut and re-sent.

## What would help

State the 2 to 4 options limit in `notes --help` (for `--option` and
`--questions-file`) and in the Questions section of `docs/review.md`.
