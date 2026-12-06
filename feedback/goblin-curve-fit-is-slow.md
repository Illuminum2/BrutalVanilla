# Keying dense curves is so slow that a build takes over a minute

- Area: tooling
- Mob: goblin, update (animations)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

Lying down needs parts worked out together (the legs hang from the root, not
from the body), so their channels are sampled functions. Keyed with
`animate.curve` (about 20 channels, 4 to 8 s), `build goblin` had not finished
after more than a minute and was stopped. With `gait.fit_keys` the same four
animations take about 3 s each; `build` still needs over 50 s of CPU time, nearly
all for the older animations, and `check` about 2 minutes.

## What would help

Likely (not profiled): `animate._verify` calls `geometry._channel_value` once per
sample, which sorts and converts all keys each time. `animate._play` already does
many times at once. A `Timeline` option to turn the whole mob about a point, legs
included, and to rest it on the ground would replace the goblin's `grounded()`.
