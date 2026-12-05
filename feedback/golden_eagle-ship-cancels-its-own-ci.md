# ship can leave a pull request without any CI run

- Area: workflow
- Mob: golden_eagle, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

`ship` pushes and marks the pull request ready right after. Both events
start `check.yml` in the same concurrency group with `cancel-in-progress`.
Here the run of the push (still a draft, so all its jobs are skipped) came
second and cancelled the run of `ready_for_review`. The pull request was
ready with one cancelled and one skipped run, and nothing had been checked.
`gh run rerun <the cancelled run>` fixed it.

## What would help

Put the draft state into the concurrency group in
`.github/workflows/check.yml`, so a skipped draft run cannot cancel a real
one, or let `ship` confirm that a run started.
