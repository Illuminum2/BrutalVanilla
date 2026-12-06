# Feedback: crocodile

- Agent: Claude Code, Claude Opus 5.5 (the owner's change requests; the first version was made in an earlier session)
- Sessions: at least 3 (the third: the move to the layered clips, run without anyone on the review page)
- Rounds: 4 notes answered before the first Ship; for the change requests 1 question, answered "Yes, ship it", and no notes; for the layers pass none (no one on the review page; checked with measure, joints, check and preview)

## What worked well

- The warnings of `check` listed every missing animation and the old name `lunge`.
- `measure --pose` found the jaw 2.9 texels below the ground in the bite before the contributor saw it.
- One parameter for the added head width built the form `old`, with the same animations as the main model.
- Layers pass: `measure --animation` prints each loop section's seam, so every loop was closed in numbers before anything was rendered; `check` caught the one that did not close (a body-scale breath 0.00204 off).
- Layers pass: `preview --camera ... --time ... --standing` showed `bask` and `sleep` side by side in one picture, enough to see that they read apart.

## What did not work

- `style/palettes/README.md` conflicted again, because every mob adds its rows at the same place. One file per ramp, or rows sorted by name, would avoid most of it.
- `joints` marks an opening mouth as gaps, so real faults are hard to find in its list.
- In a new checkout the first `notes --wait` handed over the old approvals and ended with "commit and push the update now", before anyone had looked at the changes.
- Layers pass: `joints` has no `--model`, so neither the old animations nor the form `old` could be checked without copying a `.bbmodel` over the main one ([crocodile-joints-no-model.md](crocodile-joints-no-model.md)).
- Layers pass: the owner's 4 December request asked for a loop section in `death_roll`, the brief for this pass listed loop sections for `hiss` and `eat_ground` only. I left `death_roll` without one; its roll speeds up and slows down through the whole clip, so a seamless one-turn loop would need the roll rebuilt with a steady middle.

## Tips and tricks

- Net jaw angle is head plus jaw: raise the head by half of what the jaw opens to keep the jaw tip off the ground.
- A roll of two whole turns can end on 720 degrees, which looks like the rest pose, so it needs no turn back.
- Layers pass: a loop section with a breath on the body's scale needs `tolerance={"scale": 0.001}` on the Timeline; the default 0.002 leaves the seam just over `check`'s limit.
- Layers pass: pick the loop section's length first, then make every period inside it divide it (hiss: jaw tremble 0.25 -> 0.2 s so that 1.6 s holds 8).

## Problems found

- `run`: the front legs sink 1.03 texels into the back of the jaw, over the aim of 1. A smaller swing (22 to 19 degrees) hardly changed it. The contributor was told and chose to ship.
- The scars of the form `old` are hard to see in a still picture. The contributor was told and chose to ship.
- Layers pass: `joints` still lists the open mouth's teeth and the lying pose's leg-to-tail and head-to-leg gaps (0.6 to 1.7 texels) as CHECK, as it did for the old `idle` and `sleep`; they are the same poses as before and were left as they were.
