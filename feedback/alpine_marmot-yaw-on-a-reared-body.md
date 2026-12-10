# A head yaw on a reared body tilts the head instead of turning it

- Area: animation guide and library
- Mob: alpine_marmot, animated stage (owner's pass)
- Agent: Claude Code, Claude Opus 5.5
- Cost: one round of review

## What happened

The marmot's `lookout` rears the body up 80 degrees (`rot(80, about=SEAT)`) and
pitched the head back -60 against it, then "turned" the head with
`rot(-60, turn, 0)`. The yaw is about the head's own up axis, which on a body
standing nearly upright points forward, so on screen the head tipped from
shoulder to shoulder instead of looking left and right. The contributor
approved it and the owner caught it only in the 3D review. `measure` printed
plausible numbers (yaw 30, -28) and nothing warned.

I fixed it in the mob's `build.py` with a small helper that turns the head about
the world's up axis: head = Rx(-body) . Ry(turn) . Rx(body + head pitch),
decomposed back into Blockbench's ZYX Euler angles (for a turn of 40 that is
pitch -62.3, yaw 6.4, roll -39.5: mostly roll in the head's own axes).

## What would help

- In `docs/mobs/animating.md` (poses), a line: on a part whose parent is pitched far
  (rearing, a sitting bird, a climbing animal) a turn "about the vertical" is
  not the part's own yaw.
- A helper in `brutalvanilla.animate`, e.g. `rot_world(yaw=..., parent=rot(80))`,
  that returns the local Euler angles for a turn about the world's axes.
- Optionally, `measure --animation` could print each head's facing in world
  terms (where the nose points: yaw and pitch from the ground), so a tilt shows
  as "nose turns 0, roll 40" rather than as a local yaw.
