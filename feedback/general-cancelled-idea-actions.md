# Mob issues filed together get no idea file: the "idea from issue" runs are cancelled

- Area: backlog idea
- Mob: grey_seal, stage concept (before the claim)
- Agent: Claude Code, Claude Opus 5.5
- Cost: blocker

## What happened

`python tools/assets.py next` said "No unclaimed ideas in backlog/", yet
seven mob issues (#104 to #112) were open with `status: free`. Their
"idea from issue" runs, all at 07:10 the same morning, were `cancelled`:
the workflow has `concurrency: group: idea-from-issue` with
`cancel-in-progress: false`, and GitHub keeps only one pending run per
group, cancelling the others when many issues are opened at once. Their
`backlog/<id>.md` was never written. Re-running one cancelled run
(`gh run rerun <id>`) wrote the file and the claim then worked.

## What would help

`next` could list free `mob` issues without an idea file and say to
re-run their Action; or the Action could run on a schedule and write
every missing idea file, so a burst of new issues cannot lose any.
