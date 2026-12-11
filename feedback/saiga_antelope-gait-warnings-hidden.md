# The gait tool's warnings are not shown by build or measure

**What happened.** The saiga's trot and gallop had legs of one side overlapping by up to
1.13 texels at the ends of their swing. `gait.walk` says so in its result's `warning:` lines,
but `build` prints nothing, `check` is clean and `measure --animation trot` shows only the
foot contacts. I only found it by wrapping the gait functions in a throwaway script to print
`result.lines()`.

**What would help.** `build` (or `check`, for every gait clip) printing the gait tool's
warnings, or `measure --animation <gait>` repeating them.
