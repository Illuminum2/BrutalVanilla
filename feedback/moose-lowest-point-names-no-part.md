# `measure --pose` says how low the lowest point is, not whose it is

- Area: tooling
- Mob: moose, stage animated (forms)
- Agent: Claude Code (Claude Opus 5.5)
- Cost: minor

## What happened

On the old bull, `measure moose --model moose_old.bbmodel --pose lying_awake` printed
`lowest point y -1.19 (ground 0)` while every leg was on the ground or lifted. Which part
went into the ground (it was the old bull's longer dewlap, a flat plane) I found only by
adding trial poses to `POSES` with other dewlap angles and measuring each.

The same holds for animations: `measure --animation` lists the feet only, so a flat part or
a chin under the ground during a clip shows nowhere.

## What would help

Name the part and box of the lowest point (`lowest point y -1.19 (ground 0): bell/bell`),
and in `measure --animation` a line per frame or a summary of the deepest non-leg part.
