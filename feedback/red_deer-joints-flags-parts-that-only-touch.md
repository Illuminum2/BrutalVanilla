# `joints` calls every touch at rest a joint, and has no `--model`

**What happened.** On the red deer `joints` marks CHECK for pairs that
touch at rest by chance and are no joint at all:

- the neck and the forelegs (and their shoulder boxes): the neck's base
  hangs beside the shoulder inside the chest. While lying the forelegs
  fold under the body and the "gap" grows to 3 texels; in the alert
  (neck up 18 degrees) 0.73 texel at (2, 15, -9), a point inside the
  chest. The alert's was already there before this pass.
- the old stag's ears and the lower antler beam: the wider antler
  touches the ear at rest, and the ears laid back in `run`, `roar` and
  `clash` open a "gap" of 0.5 to 0.7 texel between two parts of the head
  (`run` and `roar` are unchanged from before this pass).

Nothing opens into the model at any of these; each had to be checked by
hand against the box extents. Telling them from real joints (a leg
leaving its socket) took most of the time spent on `joints` for this mob.

Running `joints` on a form needs the form's `.bbmodel` copied over the
main model and restored afterwards, since it has no `--model`; and the
whole model through all 13 clips takes about three minutes, past the
shell's two-minute limit.

**What would help.** Count as a joint only a pair where one part hangs
from the other (parent and child, or siblings whose pivots lie in each
other's boxes), and report the others apart, or not flag a gap whose
point lies inside a third cube. `--model` as `measure` and `preview`
have it, and `--animation` taking several names.

Seen again for woolly_rhinoceros: `tail/tail_tuft - body/rump: gap 5
... CHECK` whenever the tail lifts (the tuft hangs from the tail, not
the rump), and the throat fur (on the head) against the forelegs and
chest, which it only touches at rest. Every animation's output had these
CHECK lines to read past.
