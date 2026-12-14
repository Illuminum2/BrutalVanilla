# Idea file missing: the "idea from issue" runs were cancelled

Issue #113 (Alpine chamois) was `status: free`, but `backlog/alpine_chamois.md` was never written:
all three "idea from issue" runs for it (opened, labeled, labeled at the same second) ended
`cancelled`, so `next` said "no unclaimed ideas" and `claim` could not run. Rerunning one of
the cancelled runs (`gh run rerun`) wrote the file and the claim worked.

What would help: `next` could also list `mob` issues with `status: free` that have no idea file,
and say to rerun the Action; or the workflow could use a concurrency group per issue so the
same-second duplicate events do not cancel each other.
