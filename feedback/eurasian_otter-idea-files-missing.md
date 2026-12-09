# Free mob issues without idea files: `next` said the backlog was empty

## What happened

`next` printed "no unclaimed ideas in backlog/" while eleven owner issues (#103 to #114) were open
with `status: free`. None had its `backlog/<id>.md`: the `idea from issue` Action has no run for any
of them (they were opened in one batch at 07:10; perhaps the issues were made in a way that does not
fire `issues: opened`). Removing and re-adding the `mob` label on #114 fired the Action, which wrote
`backlog/eurasian_otter.md`, and `claim` then worked.

## What would help

- `next` could list open `mob` issues with `status: free` that have no idea file yet, and say that
  re-labelling the issue writes it.
- Or a scheduled run of the Action that writes the idea file for every such issue.
