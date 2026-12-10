# A loop section ending where a pose is reached kinks

**What happened.** `docs/mobs/animating.md` (Actions and loop sections) says to
put a loop section's ends "where everything has arrived". In a loop of
repeated moves (the graze's pulls, the clash's pushes) the moment a pose
is reached is a turning point: the head arrives with `ease="in"` and
leaves at once towards the next pose. With the graze's loop at
[2.35, 4.35], from one return to the next, `measure` showed no jump but a
kink of 36.3 degrees per second on the head; the clash's at [2.1, 3.3]
(on the brace pose) 20 degrees per second on the neck and 2.3 texels per second on the body. Both ends are the same
moment of a periodic motion, but the seam check compares the speed
arriving at the end with the speed leaving the start, which there point
opposite ways. Moving the ends to the middle of a move ([2.7, 4.7],
[2.4, 3.6]) brought the kink to 0 and 7 degrees per second.

**What would help.** One line in the guide: in a loop section of
repeated moves, put both ends in the middle of the same move, not on a
pose; on a held pose, where everything has arrived. A tighter
`tolerance` (0.1 degree) also lowered the kink of formulas keyed in a
loop section from 23 to 9 degrees per second (the roar's jaw).
