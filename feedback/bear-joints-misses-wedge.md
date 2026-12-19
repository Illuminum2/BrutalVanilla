# `joints` calls an open wedge "gap 0"

**What happened.** The merged bear's `eat_ground` had a notch over 4
texels wide between the skull's back and the chest, seen at once in the
game lab (#385). `joints bear --animation eat_ground` printed `gap 0` and
no `CHECK` for that joint: the gap is the distance between the two boxes,
and their lower edges still touched. The only trace was `exposed 139.06`,
which is never flagged and is described as "not a fault: paint those
texels".

**What would help.** Compare the exposed area with the joint's contact at
rest (here 139 against 56 square texels) and print `CHECK` when it is
larger, or measure how far the edges that lie inside the neighbour at
rest come out of it (here 4.2 texels). `docs/mobs/checking.md` could say
that gap 0 does not rule out a notch.
