# Model rules

What `check` refuses in a `.bbmodel`, because the game cannot take it.

## Model rules the checker enforces

A model that breaks one of these cannot be taken into the game:

- Blockbench format **Modded Entity**, box UV on every cube, whole-number UV offsets.
- Cubes only (no meshes). Sizes and rest positions on whole texels; a flat
  part is a cube of zero thickness.
- Every cube sits in a group; feet stand on y = 0.
- Where two cubes have faces in one plane, looking the same way and
  overlapping, both are painted alike there, or they flicker (z-fighting).
- Animation names are `animation.<id>.<name>`; keyframes use linear or
  catmull-rom interpolation only; no Molang, no effect keyframes; an
  animation only moves parts that exist.
- An action or a gesture starts and ends exactly in the rest pose (unless
  the vocabulary names another clip it starts from or ends in); whole
  turns count as the same pose. An ambient loops; walk, trot and run key
  no scale (breathing is the ambient `breathe`). A gesture
  plays once, is at most 2 seconds long, and its clip of one side moves
  no part of the other. A loop section closes
  ([the play table](../../reference/mob/play-table.md)).
- Textures are embedded PNGs, one texel per model unit, named `<id>` and
  `<id>_<suffix>`: `<id>_blink`, a form's `<id>_<form>`, a coat's
  `<id>_<coat>` ([forms and coats](forms-and-coats.md#forms-and-coats)).
- Every texture colour comes from the ramps the card lists.
