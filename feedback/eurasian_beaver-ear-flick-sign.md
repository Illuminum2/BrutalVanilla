# The ear flick's example turns an upright ear forward

- Area: animation
- Mob: eurasian_beaver, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`docs/mobs/animating.md#gestures` and `docs/mobs/clips/ear_flick.md` give the flick as
`x=twitch(0.05, -18)` and call it "back". By `docs/vocabulary.md#turns-pitch-yaw-roll` a positive pitch
tips the top of a part back, so on an upright ear (the beaver's, pivot at its bottom back edge) -18 tips it
forward: `preview --camera 270,0 --animation ear_flick_right --time 0.1` showed the tip towards the snout.
The beaver's flick is +18 now. The bison's ear may hang differently, so its -18 may be right for it; the
example does not say which way its ear points at rest.

## What would help

In the gesture table and the clip note, say "pitch +15 to +20 on an upright ear (top
back)" and give the sign next to the shape of the ear it was measured on.
