# Free mob issues without idea files

**What happened.** `python tools/assets.py next` said "no unclaimed ideas in
backlog/", while seven owner issues labelled `mob` and `status: free` were
open (#104 Grey seal, #106 Lion, #107 Plains zebra, #108 Reticulated
giraffe, #109 Spotted hyena, #110 Common hippopotamus, #112 Saiga
antelope). They were opened at 07:10 on 2026-12-09; the `idea from issue`
Action first ran at 07:32, so it never ran for them: no `backlog/<id>.md`
on `main`, no comment on the issues. `next` and `claim` only see the
backlog files, so these mobs could not be claimed. Removing and re-adding a
label to re-trigger the Action is an edit of the owner's issue, which the
agent's permission mode refused.

**How it was claimed.** On the new branch `mob/common_hippopotamus` (from
`origin/main`) the agent ran `tools/brutalvanilla/issueidea.py` locally
with the issue's body, title and URL (what the Action runs), committed the
idea as "Backlog: ..., from #110", and then did what `claim` does with its
own `read_idea` and `card_text`: moved the idea to `mobs/<id>/idea.md`,
wrote the card, committed "Claim common_hippopotamus", pushed with the
create-only lease, opened the draft pull request with `Closes #110`, and
set the issue to `status: concept`.

**What would help.**
- `next` also lists open `mob` issues with `status: free` that have no
  idea file, and says how to get one written.
- `claim <id> --issue <n>` writes the idea from the issue itself when
  `backlog/<id>.md` is missing (the code is already in `issueidea.py`).
- Or a `workflow_dispatch` trigger on `idea-from-issue.yml` that runs
  `issueidea.py` for every open `mob` issue without an idea file, for the
  owner to run once after opening issues in bulk.
- Side effect to check: `claim`'s label change starts the Action, which
  checks out `main` (where `mobs/<id>/` does not exist yet) and so commits
  `backlog/<id>.md` to `main` after the claim (as for tiger, walrus,
  alpine_chamois). That idea then stays in `backlog/` on `main` while the
  mob is in work.
