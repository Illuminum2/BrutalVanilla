# own_scale blocks position keys on the children

What happened: the lynx's lying idle breathes with `own_scale(anim, "body", ...)`. When a pose of
the same timeline gave a leg (`rot(90) + pos(0, 1, 0)`) or the head (`pos(0, 1, 0)`) a position
offset, `build` stopped with "animation 'idle': 'front_leg_right' already has position keys. Give
each part's channel one source". The message names the leg, not `own_scale`, so it reads as if the
timeline had keyed the leg twice. The cause: `own_scale` writes the inverse position on every part
hanging from the scaled one, so no child of a breathing body can move in that animation.

What would help: the error names `own_scale` when it is the second writer ("own_scale on 'body'
keys the position of its children; a pose moving 'front_leg_right' cannot be combined with it"),
and `docs/mobs/animating.md` (Formulas, `own_scale`) says that children keep no position channel of
their own. Better still, `own_scale` could add its compensation on top of the timeline's positions.

Workaround used: no position offsets on children in a breathing animation (the lying pose dropped
the body 5 instead of 6, so the turned legs did not need lifting).
