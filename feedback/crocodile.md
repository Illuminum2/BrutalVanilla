# Feedback: crocodile

- Agent: Claude Code, Claude Opus 5.5 (the owner's change requests; the first version was made in an earlier session)
- Sessions: at least 2
- Rounds: 4 notes answered before the first Ship; for the change requests 1 question, answered "Yes, ship it", and no notes

## What worked well

- The warnings of `check` listed every missing animation and the old name `lunge`.
- `measure --pose` found the jaw 2.9 texels below the ground in the bite before the contributor saw it.
- One parameter for the added head width built the form `old`, with the same animations as the main model.

## What did not work

- `style/palettes/README.md` conflicted again, because every mob adds its rows at the same place. One file per ramp, or rows sorted by name, would avoid most of it.
- `joints` marks an opening mouth as gaps, so real faults are hard to find in its list.
- In a new checkout the first `notes --wait` handed over the old approvals and ended with "commit and push the update now", before anyone had looked at the changes.

## Tips and tricks

- Net jaw angle is head plus jaw: raise the head by half of what the jaw opens to keep the jaw tip off the ground.
- A roll of two whole turns can end on 720 degrees, which looks like the rest pose, so it needs no turn back.

## Problems found

- `run`: the front legs sink 1.03 texels into the back of the jaw, over the aim of 1. A smaller swing (22 to 19 degrees) hardly changed it. The contributor was told and chose to ship.
- The scars of the form `old` are hard to see in a still picture. The contributor was told and chose to ship.
