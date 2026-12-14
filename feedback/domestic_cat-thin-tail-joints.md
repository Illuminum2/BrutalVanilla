# A 1-wide tail in sections cannot bend cleanly with whole-texel pivots

**What happened.** The domestic cat's tail is 1x1 in cross-section. The contributor
asked for it in three sections without a gap (note 20). Pivots must be whole
texels (`building.md`), so a section cannot turn about the middle of its end.
Three tries took three review rounds:

- pivot on the inside edge of the bend: the outside opened a wedge (note 20);
- sections overlapping by a texel, pivot on an edge of the overlap: the
  overlapping texel stuck out above or below the joint (note 22);
- no overlap, pivot on the edge on the *outside* of the bend: clean. The
  outside stays joined and the inside sinks into the section before.

That last rule only holds for bends one way. Side bends must then all go to the
side whose edge holds the pivot (the cat's curled sleep had to be mirrored for
it).

`joints` showed gap 0 in all three versions: two boxes that still touch at
one edge count as joined, however wide the wedge on the other side.

**What would help.**

- A line in `building.md` or the `checking.md` joints section on thin
  chains (tails, necks of 1 texel): turn each section about the edge on the
  outside of its usual bend, do not overlap them.
- `joints` could report the opening angle of a wedge, or the largest
  distance between the two end faces, besides the gap.
