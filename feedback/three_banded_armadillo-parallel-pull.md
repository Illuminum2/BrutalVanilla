# Parallel pulls in the main checkout

**What happened.** With other agents claiming mobs at the same time, the
first `git pull` in the main checkout failed with
`fatal: not something we can merge in .git/FETCH_HEAD: nilla`: another
agent's fetch rewrote `FETCH_HEAD` between this pull's fetch and merge. A
second `git pull --ff-only` a few seconds later worked.

**What would help.** The workflow's step 0 could say that several agents
share the main checkout, and use `git fetch origin && git merge --ff-only
origin/main` (which does not read `FETCH_HEAD`), or tell the agent to
simply retry once when the pull fails this way.
