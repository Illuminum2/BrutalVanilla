# A note left at the end of a one-shot animation cannot show its fix

- Area: review page | tooling
- Mob: red_deer, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The reviewer paused `graze` (a `once` animation) at its last frame, 7.00 s,
and left notes on how the mane and jaw move while the head is down. The
last frame of a one-shot is the rest pose, so `notes --resolve` rendered
the note's view at 7.00 s and refused: "the view did not change around the
clicked point: 0/4096 px changed". Both notes needed `--force` (#10, #15),
and the reviewer's before and after pictures show nothing.

## What would help

When a note's animation time is at the end (or start) of a `once`
animation, the page could keep the time the animation was last playing
through, or `--resolve` could also compare a time in the middle of the
animation's poses (or accept `--time`) for its evidence.
