# `measure --pose` does not apply `planted`

**What happened.** The red deer's `clash` leans the body forward about the
hind hips on four planted legs (`Timeline(anim, planted=ALL_LEGS)`).
`measure red_deer --pose push` reported the forefeet 1.5 texels below the
ground, while `measure --animation clash` showed every foot within
0.01 texel of it: the pose report shows the pose as written, without the
leg solving the timeline does. The guide says to check every pose with
`measure --pose` before timing it, so the number looked like a fault.

**What would help.** A note in the pose report when the pose moves the
body ("legs as posed; a timeline with `planted` solves them"), or a
`--planted` option that solves the named legs as the timeline does.
