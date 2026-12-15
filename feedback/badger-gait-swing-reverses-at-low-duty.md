# gait.walk's swing reverses in the air below a duty of 1/3

- Area: tooling
- Mob: badger, update 2 (#266, ground gait timing)
- Agent: Claude Code, Claude Opus 5.5
- Cost: moderate

## What happened

The issue asked for a longer run stride on 2-texel legs. The obvious
lever was a shorter duty (more flight per cycle). At duty 0.18 the run's
keys swung a hind leg -36 → +11 → -12 → +32 degrees during one swing.
`read_stride` then took the wrong backward run as the stance and wrote
a stride of 0.171 instead of 1.0 into the play data. The touchdowns in
`measure` came out wrong too (front right "down at 0.000").

The cause is in `gait.cycle`. The swing is a Hermite cubic whose end
slopes equal the stance rate times (1 - duty), and the stance travel is
covered in `duty` of the cycle. So the slopes are (1 - duty) / duty times
the travel, pointing against it. Above a ratio of 2, that is a duty
below 1/3, the cubic reverses twice inside the swing. A check of
`gait.cycle` alone, at swings of 29 to 38, found two reversals at every
duty of 0.25 and below, and none at 0.3 or above. The gallop tables in
`clips/run.md` (0.25 to 0.3) and the rabbit's and otter's bounds (0.25)
sit right at or below that limit.

A second, smaller trap: a clip length that is not a multiple of 0.1 ms
(0.78 / 5.8 = 0.134483 s) fails the build. `gait.walk` rounds its key
times to 4 decimals, and the last key (0.1345) lands past the end.

## What would help

- In `gait.cycle`, keep the swing monotonic. For example, clamp the end
  slopes to the Fritsch-Carlson limit (at most 3 times the travel over
  the swing), or ease the stance into a slower lift-off. Then
  `read_stride` cannot mistake a swing for a stance.
- Have `gait.walk` warn when a leg's swing reverses, as it warns of
  overlaps.
- Clamp the last key time to the animation's length in `gait.walk`.
- In `clips/run.md`: the stride's ceiling on short legs is set by swing
  and duty together. The game cycles the legs by distance, so the
  cadence at the plan's speed is speed / stride, and a clip's length
  only moves the gait selector.
