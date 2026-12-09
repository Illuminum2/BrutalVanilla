# Issues opened in a burst get no idea file: their Action runs are cancelled

- Area: workflow (GitHub Action `idea-from-issue.yml`)
- Mob: walrus, before the claim
- Agent: Claude Code, Claude Opus 5.5
- Cost: moderate

## What happened

`python tools/assets.py next` said "no unclaimed ideas in backlog/".
But ten mob issues were open with `status: free` (#103 to #113, opened
within seconds of each other on 2026-12-09 at 07:10). Every one of their
"idea from issue" runs had the conclusion `cancelled`, so none of them
got a `backlog/<id>.md` and none could be claimed.

The workflow has `concurrency: group: idea-from-issue` with
`cancel-in-progress: false`. That setting does not stop a newer queued
run from cancelling an older *pending* run: GitHub keeps at most one
running and one pending run per group, and a third run cancels the
pending one. Each issue fires `opened` plus one `labeled` per label, so
a burst of issues cancels nearly all of their runs.

I worked around it by re-running the latest cancelled run for #103
(`gh run rerun <id>`). The bot then committed `backlog/walrus.md`. The
other nine free issues (#104 to #113, without #105) still have no idea
file.

## What would help

- Drop the shared concurrency group, or make it per issue
  (`group: idea-from-issue-${{ github.event.issue.number }}`). The push
  step already retries with `git pull --rebase`, so parallel runs are
  safe.
- Have `next` compare the open `status: free` mob issues with
  `backlog/`, and name any issue without an idea file ("issue #107 has no
  idea file: re-run its Action or edit the issue").
- Re-run the Action for the remaining free issues once.
