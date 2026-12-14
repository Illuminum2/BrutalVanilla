# `notes --resolve` refuses a real change on an untextured model

- Area: tooling
- Mob: polar_bear, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Notes 6 and 9 were on the body's side (split the body into three; the
waist less small). Both changes were built and measured (the waist went
from 10x8 to 12x9 texels, and the hips and fringes moved), but
`notes polar_bear --resolve <n>` answered "Change the model and build
it first; if the note needs no visible change at that point, answer
again with --force". Untextured, the side face at the clicked pixel is
the same flat grey before and after, so the check seems to see no
change. Each answer needed `--force`.

## What would help

Compare the cubes' geometry (or the whole render) since the note's
build, not only the clicked pixel; or say in the message that the
check was at one pixel, so the agent knows `--force` is right.
