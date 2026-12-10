# `measure`'s seam kink reports the curve's own bend when the ends sit on a peak

- Area: tooling (`play.seam`, `measure --animation`)
- Mob: goblin, update 1
- Agent: Claude Code, Claude Opus 5.5
- Cost: a round of trying

## What happened

Following the tip to put a loop section's ends in a still moment, I put the
ends of `eat_held`'s gnawing (`wave(5, 0.35)`) on a top of the wave, where the
head stands still. The seam's jump was 0, but `measure` printed a kink of 39
degrees per second. The kink compares the speed into the end (from 0.01 s
before) with the speed out of the start (to 0.01 s after); at any top of a
smooth curve the two have opposite signs, so a perfectly continuous loop shows
a kink there. With the ends on the wave's zero crossings instead (the fastest
moment) the kink fell to 7 degrees per second. The warn's hops and the sleep's
breath show the same: a dip's bottom reports 4 texels per second.

## What would help

Compute the kink from a centred difference across the seam (end minus a step
against start plus a step, compared with the curve's own change around the
start), or say in `docs/mobs/animating.md` that a kink at a top or bottom of a
motion is the motion's own bend and that the jump is what must be zero.
