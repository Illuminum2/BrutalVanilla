# match_flush cannot fix flush texels where three or more plates overlap

- Area: tooling
- Mob: western_capercaillie, stage animated (a change to the shipped model)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The four tail-fan plates lie in one plane (they are yawed inside a
pitched parent) and overlap near their root. After the fan was tilted
from 12 to 24 degrees, `check` reported:

> cubes 'tail_outer_left' and 'tail_outer_right' have faces in one plane
> looking the same way, painted differently on 1 texels (first:
> tail_outer_left up 0,8)

`texture.py` already calls `sheet.match_flush()` last, and calling it in
a loop until it returned 0 changed nothing. `modelspace.flush()` stores
only one covering cube per texel (`out[...] = name`, the last one wins),
so `flush_pairs` holds the pair (outer_left -> outer_right) but not the
reverse one. `match_flush` copies only from the cube that comes first in
the model, so it never paints outer_right's texel, and the check keeps
finding the difference.

Workaround at first: paint the fan's root (|x| < 2.5, z < 4.2) with one plain
shade before `match_flush`. Later the plates were stacked by pitch (1.5 degrees apart) so they no
longer share a plane, and the workaround was removed; see
`western_capercaillie-check-misses-rotated-coplanar-plates.md`.

## What would help

Make `flush()` / `flush_pairs()` return every covering cube for a texel
(or make the pairs symmetric), so `match_flush` can always settle what
`check_flush` reports.
