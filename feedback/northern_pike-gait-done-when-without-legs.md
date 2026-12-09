# The gait checks of the Done-when do not fit a fish

- Area: guide (the brief's and the skill's Done-when)
- Mob: northern_pike, stage animated (move to the layers)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The move's Done-when asks that "`measure` shows each gait's slide and sink under
their aims". The pike's only gait is `swim` and it has no legs: `measure pike
--animation swim` prints "no legs (no group with 'leg' in its name)" and no
slide or sink. The point is met trivially, which reads as skipped. Nothing
checks a fish's swim instead (that its wave runs from the body to the tail, or
that a strike over it keeps the tail fin on the tail).

## What would help

A line in the skill's Done-when that a gait without legs has no foot figures,
and what to check instead for a swim (the seam of its loop, which `measure`
could print for gaits as it does for loop sections).
