# No way for a clip to keep the eyes shut (sleep)

- Area: animation
- Mob: grey_seal, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The contributor asked for the seal's eyes to be closed while it sleeps
(note 7). The blink texture (`grey_seal_blink`) has the eyes shut, but
nothing lets a clip ask the game to show it: the style guide forbids an
eyelid part that slides out of the face, and `[play]` has no texture
key. I added free-named marks to `sleep`,
`marks = { eyes_shut = 2.0, eyes_open = 8.8 }`, as a proposal; the
review page does not show them and the game side knows no such names.

## What would help

A documented way for an action to hold the blink texture between two
moments (named marks such as these, or a `[play]` key), shown on the
review page, and a line on it in the sleep clip note.
