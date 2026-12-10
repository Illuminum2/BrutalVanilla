# A planted Timeline's loop section fails the seam check at the default fit tolerance

- Area: tooling
- Mob: western_capercaillie, stage animated (moving to the layered animations)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`display` keeps the old clip's `Timeline(anim, planted=("leg_right", "leg_left"))` and a body yaw
`wave(8, 1.6)` added on top. With its loop section exactly one period of the wave long (1.75 to
3.35 s), `check` refused it:

    the loop section 1.75 to 3.35 s of 'display' does not close: 'leg_left' rotation by 0.224 degrees between its two ends

The intended curve is the same at both ends; the difference is the fit. The Timeline's default
tolerance is 0.5 degree, the seam limit 0.2, so any channel that is keyed by fitting (the planted
legs here, solved against the turning body) can miss the seam limit by its fit error alone.
`Timeline(..., tolerance={"rotation": 0.1})` fixed it (seam jump 0.02 degree).

## What would help

- `Timeline.write()` could fit the channels of a clip with a loop section in `[play]` more tightly
  at the two ends (or put a key at each end), since it cannot know the card; or `check`'s message
  could name the fit tolerance as a cause and the `tolerance=` fix.
- A sentence under *Actions and loop sections* in `docs/mobs/animating.md`: "a fitted channel can miss
  the 0.2-degree seam limit by its fit error; tighten the timeline's tolerance".
