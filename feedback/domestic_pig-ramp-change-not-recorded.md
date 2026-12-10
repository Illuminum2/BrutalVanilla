# A note answered by changing a ramp records no diff for a revert

- Area: review page
- Mob: domestic_pig, stage texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Note 3 asked for a rosier light pink. The fix was a change to the mob's
own new ramp, `style/palettes/pig_skin.hex`, outside `mobs/<id>/`.
`notes --resolve 3` said "change recorded: no change to the mob's source
files was recorded with that answer", so a later revert request would
have no diff to undo.

## What would help

Record changes to the ramps the card lists (`style/palettes/<ramp>.hex`)
with the answer's diff, as for the mob's own files.
