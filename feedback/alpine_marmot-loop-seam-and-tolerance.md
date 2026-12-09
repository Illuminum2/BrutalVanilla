# A tighter key tolerance made a loop seam worse before it made it better

- Area: animation (tooling)
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor

## What happened

`graze`'s loop section [1.0, 1.75] sits on the chewing, `wave(3, 0.25)`.
With the default tolerance the seam jump was 0.142 degrees (limit 0.2).
`Timeline(anim, tolerance={"rotation": 0.15})` gave a jump of 0.044 but a
kink of 10.2 degrees per second; 0.3, 0.2 and 0.1 each gave "none" for
both. Which keys the fit places near the loop's ends is chance.

## What would help

A way to tell the timeline where the loop section is
(`Timeline(anim, loop=(1.0, 1.75))` or `t.loop(1.0, 1.75)`), so it puts a key
at both ends and makes the two segments there match, as it already does at
the seam of a looping clip.
