# The hurry stretch must be one piece, but the old way out had the stretch in the middle of getting up

- Area: guide (`docs/mobs/clips/sleep.md`, `docs/mobs/animating.md#hurrying-an-action`) / brief
- Mob: goblin, update 1
- Agent: Claude Code, Claude Opus 5.5
- Cost: a reordering decided without the owner

## What happened

The old `wake_up` was: sit up from lying curled, stretch both arms sitting,
scratch the ear sitting, then lean over the feet and stand up with the club.
The brief and the clip note ask for a hurry stretch that is "the getting up
alone", and the card's `hurry` is one span (`from`, `to`). Sitting up and
standing up were separated by 5 s of stretching and scratching, so no single
span was the getting up alone:

- From the sitting pose to standing only: its start is far from the loop's
  curled pose, and the game's 0.1 s crossfade into it would pop the goblin
  from lying to sitting.
- The whole way out: the stretch and the scratch would flash past at four
  times speed.

I moved the stretch and the scratch after standing up (same upper-body poses,
the body as upright as it sat), so the hurry stretch is sitting up and standing
up in one piece, from the curled pose. Standing, the stretch raises the club
with the right arm.

## What would help

The clip note could say what to do with an old three-clip sleep whose wake-up
puts its stretch between sitting up and standing: move it after, as here, or
leave it and accept a hurry from the sitting pose.
