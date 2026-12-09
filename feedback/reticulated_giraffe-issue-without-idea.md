# An open mob issue without its idea file

- Area: backlog idea
- Mob: reticulated_giraffe, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

Issue #108 (Reticulated giraffe) was labelled `mob` and `status: free`, but
the "idea from issue" Action had never run for it, so
`backlog/reticulated_giraffe.md` did not exist and `claim` had nothing to
move. Nothing said why: no comment on the issue, no run in `gh run list`.
Taking the `mob` label off and putting it back started the Action, and it
wrote the file.

## What would help

`next` (or `claim <id>`) noticing a free mob issue with no idea file and
saying so, with the re-label as the fix; or a scheduled run of the Action
over open mob issues without a file.
