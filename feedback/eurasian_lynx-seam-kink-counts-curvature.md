# The seam kink counts a formula's curvature as a kink

What happened: the lynx's `pounce` loops over the hind-end wiggle, `between(wave(3, 0.25), ...)` on
the body's yaw and `wave(8, 0.25, -0.1)` on the tail, loop section 0.6 to 1.1 s (two whole
periods, inside the fade). `measure lynx --animation pounce` printed `seam kink: rotation 49.9
degrees per second ('tail')`. Tightening the timeline's rotation tolerance from 0.1 to 0.03 and
moving the fades further out changed nothing. The cause is in `play.seam`: it compares the speed
over the last 0.01 s before the end with the speed over the first 0.01 s after the start. For a
fast sine away from its zero crossing these one-sided differences differ by its curvature times
the step: 8 * (2 pi / 0.25)^2 * 0.01 = 50 degrees per second, exactly what it printed. The curve
has no kink at all.

What would help: measure the speed with differences centred on the seam (the speed into the end
from end - step to end, compared with the speed out of the start from start to start + step, both
against the same second difference), or print the kink next to what a smooth curve of the same
curvature would show, so a wiggle or a chewing nod in a loop section does not look broken.

Workaround used: none needed; the number is left as it is and judged as no kink.
