# Review page broken after merging main under a running server

**What happened.** I started the review page in a new session and then
merged `origin/main` into `mob/walrus` (the clip notes had moved to
`docs/mobs/clips/`, and the tools had changed). The running server kept
serving, but the contributor saw a bare unstyled page ("Mob review",
four plain buttons, "No notes yet", no model) with no error in its log.
Stopping it and starting it again fixed it.

**What would help.** "Pull first" in the workflow could say to start the
review page only after the pull or merge, or to restart it after any
merge that touches `tools/`. Better still, the server could notice that
its files changed and say so, or stop.
