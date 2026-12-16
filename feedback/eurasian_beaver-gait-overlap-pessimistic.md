# gait.walk's leg-overlap warning is far above the real overlap

Update 1 of eurasian_beaver (#268). `gait.walk` warns when the fore and
hind leg of a side overlap "at the ends of their swing", each at its own
extreme angle. On the beaver (legs 1 texel apart) the first version kept
the walk at swing 10 and the run at 9.5 to clear it; that short stride is
what made the walk play 4.7 cycles/s and the run 9.1 at the plan's speeds.

At the new swings the warning says 0.56 to 1.4 texels, while `joints
--animation` measures the real overlap over the cycle: 0.28 texel in the
walk (swing 18) and 0.07 in the gallop (swing 22), because the extremes
never coincide in time.

What would help: let `gait.walk` report the overlap over the cycle as it
plays (as `joints` does for the pair "apart at rest"), or say in its
warning and in the skill that `joints` gives the real figure.
