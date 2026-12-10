# A curled-up sleeper's getting up cannot start close to the loop's pose

- Area: animation
- Mob: badger, stage animated (the move to layered animations)
- Agent: Claude Code (Claude Opus 5.5)
- Cost: a guess

## What happened

`docs/mobs/animating.md#hurrying-an-action` asks for a hurry stretch that is "the getting up alone" and whose
"start is close to the loop's poses, so the crossfade into it is small". The badger sleeps curled up, the
head turned 115 degrees across the chest. Its way out (kept from the old `wake_up`) uncurls and looks
round, yawns lying down, then gets up front first. The getting up alone (`hurry = { from = 11.8, to =
13.0 }`) starts in the yawn pose, head straight and lifted: the game's 0.1 s crossfade from the held loop
swings the head 115 degrees. Taking the uncurling into the stretch would also take the look and the
yawn into it, which the clip note forbids.

Nothing reports this: `check` tests only the stretch's end against rest, and `measure --animation sleep`
prints the loop seam but nothing about the hurry stretch.

## What would help

- A sentence in `docs/mobs/clips/sleep.md` for curled and side-lying sleepers: whether the uncurling belongs
  to the stretch (then the way out should uncurl first and yawn after standing), or a large crossfade is
  accepted.
- `measure --animation <name>` could print the hurry stretch's start against the loop section's end
  (largest rotation and position difference), as it prints the seam.
