# The idea Action never ran for an owner's mob issue

Issue #102 (Musk ox) had the `mob` label and `status: free`, but no
`backlog/musk_ox.md` on `main` and no run of `idea-from-issue` for it, so
`next` did not list it and `claim musk_ox` could not work. Removing and
re-adding the `mob` label triggered the Action, which wrote the idea.

What would help: `next` (or `claim <id>`) could list open `mob` issues
without an idea file and say "re-label the issue to run the Action", or a
scheduled run of the Action could pick up such issues.
