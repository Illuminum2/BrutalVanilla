# The game's looking, added to the head of a reared body, tilts the head

- Area: animation (guide, game side)
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: not blocking; a fault to expect in the game

## What happened

`lookout` must leave the head unclaimed so that `whistle` plays on it
(docs/mobs/animating.md, Gestures). The guide also says the game turns the
`head` towards what the mob looks at "on top of every clip, ... quiet while
an action claims the head". So during the watch the game adds its looking
to the head of a body reared 80 degrees. A yaw added there is a turn about
the reared body's long axis: the head tips from shoulder to shoulder
instead of turning (the fault the owner found in the old `lookout`,
[alpine_marmot-yaw-on-a-reared-body.md](alpine_marmot-yaw-on-a-reared-body.md)). The
whistle's own offset is safe: it is a pitch, the innermost of the three
angles, so it nods in the head's own frame whatever the turn.

## What would help

One of: a play key that keeps the game's looking off a part without
claiming it (`lookout = { no_look = true }`), so gestures still play; or the
game adding its looking in the world's frame, not the part's; and a line in
"What the game moves itself" on which it is.
