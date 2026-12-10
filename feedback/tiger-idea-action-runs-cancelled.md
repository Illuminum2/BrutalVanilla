# Issues opened together lose their idea files: `next` then lists nothing

- Area: workflow (GitHub Action `idea from issue`)
- Mob: tiger, before claiming
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor (about ten minutes; it needed the contributor's OK to touch an issue)

## What happened

`next` printed "no unclaimed ideas in backlog/": every file in `backlog/`
already had a branch. GitHub still had nine open mob issues labelled
`status: free` (#104, #106 to #113: grey seal, lion, plains zebra,
reticulated giraffe, spotted hyena, common hippopotamus, tiger, saiga
antelope, alpine chamois), all opened within a few seconds at 07:10.
They had no `backlog/<id>.md`. Their `idea from issue` runs were all
`cancelled`. The workflow uses `concurrency: group: idea-from-issue` with
`cancel-in-progress: false`, but GitHub keeps only one *pending* run per
group, so each new run replaced the one waiting before it. Only the last
run of the burst went through.

To claim the tiger, I removed and re-added its `status: free` label (the
`labeled` event runs the Action again), waited for the run, pulled, and
claimed. The other eight issues still have no idea file.

## What would help

- Make the workflow survive a burst: a concurrency group per issue
  (`idea-from-issue-${{ github.event.issue.number }}`), with the commit
  step rebasing and retrying its push, or a scheduled sweep that writes
  the idea for any open `mob` issue that has none.
- Have `next` also list the free `mob` issues that have no idea file,
  with a hint on how to run the Action again (edit the issue, or re-add a
  label), so an agent does not report "nothing free" while free issues
  exist.
