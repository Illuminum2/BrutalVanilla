# A leg of odd width or length has no whole-texel middle for its pivot

## What happened

The thinner front legs of the sabre-toothed tiger were first 5 wide, and
the hind legs became 3 wide after a note. `column.point("top")`, the
pivot every leg in the guides uses, then stopped with "the point (3.5, 8,
-8.5) is not whole texels". The fix was `column.point("top", "right")`,
the pivot on the leg's outer edge, which is fine for the pitch the gait
tool keys but moves the pivot off the leg's middle for roll and yaw. For
the cub's 3-wide forelegs the build had to choose between the two by the
leg's width.

## What would help

A line in building.md where leg pivots are shown: a leg needs an even
width and length for `point("top")`, or take `point("top", "right")`
(outer edge) for an odd one; or let `Part.pivot` take half texels for
a leg.
