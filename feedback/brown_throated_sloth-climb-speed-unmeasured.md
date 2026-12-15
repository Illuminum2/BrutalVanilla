# A climb's natural speed cannot be measured or checked

- Area: tooling
- Mob: brown_throated_sloth, update 1 (#253)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

#253 lists the sloth's `climb` with "no natural speed yet". `animating.md` says a climb is
played by time and its speed belongs in `behaviour.md`, but nothing measures it: `measure
--animation climb` says slide is measured for walk, trot and run only, `play.json` gets no
stride (the vocabulary gives `climb` no `by_distance`), and `behaviour_check.py speeds` keeps
showing `-` for it after the re-time. I checked the claws with a throwaway script: the middle
of each limb projected on the body's long axis in the cling pose (80 degrees nose up), its
speed while it moves down. It gave 0.26 blocks/s on the female and male, 0.17 on the young.

## What would help

A `measure --animation climb` that reads the stride along the trunk (the body's long axis in
the clip, or a `[play] climb = { along = ... }` hint), and a `stride` for `climb` in
`play.json`, so `speeds` can show the factor and #253 can tick the row from the tool's output
rather than from `behaviour.md`.
