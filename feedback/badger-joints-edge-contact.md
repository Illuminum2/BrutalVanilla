# `joints` flags a gap where two cubes only touched along an edge

- Stage: animated (owner's pass, a model change after Ship)

**What happened.** Adding a 4x1x1 claw box in front of each hind foot (y 0..1, z 2..3) made the
claw's top edge touch the bottom edge of the flank fur plane (`fringe_*`, x ±5, y 1..3, z 0..3)
along a line. `joints` lists the pair at rest with "overlap 0, contact 0" and then flags
`CHECK` gaps of 0.53-1.06 texel in `warn`, `run`, `fall_asleep`, `sleep` and `wake_up` as the leg
swings away from the hanging fur. Nothing is cracked: the fur hangs from the torso and the foot
was never attached to it. Before the claws, the same pair only touched along the leg's front edge
and the gaps stayed under 0.31.

**What would help.** Treat a pair with contact area 0 at rest as "apart at rest" (report it only
when the cubes meet), or at least leave its gap out of `CHECK`. Then a new box that happens to
touch an unrelated part along one edge does not add CHECK lines that need explaining.

**Again (2026-12-06, layered animations pass).** The hidden neck filler touches the front legs' top
edges along a line at rest ("overlap 0, contact 0"). With the bite now of the head alone, the neck
follows the head 0.5 texel forward and `joints badger --animation attack` flags `neck - front_leg_*`
with a CHECK gap of 0.54. The neck is buried in skull and torso; nothing opens.
