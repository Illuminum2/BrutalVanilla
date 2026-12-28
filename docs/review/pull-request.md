# The pull request

What it must hold, and whose approval counts.

## In the pull request

The pull request touches one mob's folder (plus a new ramp in
`style/palettes/`, the backlog file the claim moved, and the agent's
[feedback](../../feedback/README.md): its note `feedback/<id>.md` and any
problem files), and:

- `python tools/assets.py check <id>` is clean (the pull request's checks
  run it too);
- the preview images in `mobs/<id>/preview/` were made by
  `python tools/assets.py preview <id>` from the committed model;
- the [style checklist](../../style/style-guide.md#checklist) holds;
- anything not the author's own work has its origin recorded
  ([CONTRIBUTING](../../CONTRIBUTING.md#recording-origin)).

The draft pull request gets a push after every stage, so the owner may
look early and comment. The reviewer looks at the preview images first,
and may open the `.bbmodel` in Blockbench or run the review page on the
branch for a closer look.

## Approval

Only the owner's approval of the pull request counts; an approval or
Ship on the review page does not. When the owner approves, the stages they
approved get their date under `[approved]` in `mob.toml` (set by the
owner, or by the agent on the owner's word in the pull request), for
example `model = 2026-12-01`, and the owner merges the pull request on
GitHub. A new mob's pull request is merged only by the owner, and only
after reviewing it: neither a contributor nor an agent merges, approves
or auto-merges it. Changes the owner asks for are made on the same
branch.

Changing an approved stage later (a new model under an approved texture,
say) needs a new review of that stage and every stage after it; the old
dates are removed in the same pull request.
