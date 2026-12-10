# A formula of time gets an array, which the animating guide does not say

- Area: animation
- Mob: alpine_ibex, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`docs/mobs/animating.md` allows "any function of time in seconds". A plain
Python function with `max(0.0, ...)` in `Timeline.add` failed with
`ValueError: The truth value of an array with more than one element is
ambiguous. Use a.any() or a.all()`: the tool calls it with all sample
times at once. `np.maximum` works.

## What would help

Say in the guide that the function gets a numpy array, or call it once
per time when the array call fails.
