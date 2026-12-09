# Free mob issues without idea files: `next` said the backlog was empty

## What happened

`next` printed "no unclaimed ideas in backlog/" while eleven owner issues (#103 to #114) were open
with `status: free`. None had its `backlog/<id>.md`, although the `idea from issue` Action had run for them: for the otter,
the tiger and the walrus some runs were `cancelled` (the `idea-from-issue` concurrency group, with
the whole batch opened at once) and others `success`, yet no file landed on `main`. Removing and re-adding the `mob` label on #114 fired the Action, which wrote
`backlog/eurasian_otter.md`, and `claim` then worked.

## What would help

- `next` could list open `mob` issues with `status: free` that have no idea file yet, and say that
  re-labelling the issue writes it.
- Or a scheduled run of the Action that writes the idea file for every such issue.
