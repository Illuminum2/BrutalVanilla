# Reading notes

What `notes <id>` prints, and how to act on it. For the agent.

## Reading the notes

`python tools/assets.py notes <id>` prints the open notes with
what they are on (part, cube, face, texel and the part's pivot; a reference image and its
pixel; a card table or a heading; a choice and its answer; questions and
their answers), the stage
they belong to (and, for a note on an earlier stage's tab, that this
stage's work is to be redone), the camera and the `preview --camera ...`
command that renders the reviewer's exact view; then the answered notes,
the approvals, Ship and reopened stages, and where the mob stands now.
A note may carry the reviewer's **selection** (`selected:` lines): parts
with everything in them, boxes (all, or all but some cells) and single
cells in the box's own coordinates with each cell's middle in model
coordinates. The note is about exactly these: change those, and say in
the answer which.

## Sketches in a note

A note may carry a **sketch** (`sketch:` lines): what the reviewer drew
on the model, in numbers. Positions are whole texels in the clicked
cube's own coordinates, the numbers of `box.at` in `build.py`, and again
in model coordinates; the face is the side it grows out of.

- `solid`: add exactly these texels of geometry, in that part so they
  turn with it: extend the box on that face, or add a box there.
- `outline`: a schematic. Something of about that shape and size belongs
  there; you choose the boxes, and say in your answer what you built.
- `paint` with a ramp and step: paint those texels of that face in
  `texture.py`, as a rule, not texel by texel: with **Vary shade** the
  steps are random neighbours, so read an area as "this ramp around this
  step, broken up".
- `paint ... face(s) of the sketched voxels`: the colours of the new
  geometry's faces, by the voxel's cell in the cube's coordinates and the
  side: paint the texels of the box you build there accordingly.
- `paint` marked `custom, NOT IN THE CARD'S RAMPS`: never paint the raw
  colour. Take the nearest colour of the card's ramps and say so in your
  answer, or, when nothing is near, ask on the page whether a new ramp is
  wanted.

The sketch is the reviewer's drawing, not a measurement: where it would
break the animal, the style guide or the rig, object as for any note
([objections](../../mobs/AGENTS.md#notes-and-objections)). `--render` does not
draw the sketch.

## Where a note was written

Each note also says where the reviewer was (`where:` the tab, a
reference image enlarged or beside the model, flat grey or the texel
grid where they are not the tab's default, the texture sheet or a model
beside), which model and build it was written on (`model:` the main
model, a form, a coat of one or an option file, with a short hash and the file's
time, and "the model has been rebuilt since this note" when the file has
changed since: the note may describe an older state), and for a note on
the model the animation (`animation: walk at 0.17 s of 1.00 s (frame 5
of 30 at 30 fps, paused)`, or `rest pose`). Where the reviewer had
clips added, the line names them, and says when an action's loop
section was held: `animation: whistle over lookout with the ambients at
0.40 s of 0.60 s (...)`, `graze at 2.00 s of 6.00 s (..., playing, its
loop section held)`. The note is then about the clip as it looks with
those under it, and its `preview --camera` command carries them
(`--over lookout --standing`, and `--clock <s>` for how far the added
clips had run on), so the rendered view is the reviewer's. Notes written
before these were kept show what they have.
`--render` writes the open notes' views to `preview/work/note_<n>.png`
with the clicked point marked. A note on several points (`at: 3 points,
all meant together: ...`) lists each and marks them all: the note asks
for the same change at every one. A note written on the texture sheet
(`at: texel (12, 4) of the texture sheet: body/torso face north texel
(3, 2)`, or several texels "all meant together") is about those texels
of the texture and the faces that use them; it has no before picture.
A note may also be on points of several kinds at once, listed in one
`at: N points, all meant together` line: points of the model, texels of
the texture sheet and `reference image refs/<file>, pixel (x, y)`.
After a change, build the model and
answer with numbers: `notes <id> --resolve <n> --reply "snout 4 -> 3
texels long"`.

## Attached images

A note's attached images are printed as `attached image:
mobs/<id>/review/attachments/<file>` lines. Look at them as at any image
([looking at images](../../mobs/AGENTS.md#looking-at-images)): the ones the note
needs, one at a time. They are never committed; a note written on
another computer names images that are not there.

## A note on a reopened stage

A reopened stage ("reopened: stage 'texture' with note #7, a detour from
stage 'animated', shipped") keeps the card's `stage` and the approvals:
change that stage, rebuild the later ones, answer the notes and wait for
the reviewer's confirm ("confirmed: ... back to stage 'animated',
shipped"); [the workflow](../mobs/workflow/going-back.md#back-to-an-earlier-stage) has the
steps. `ship` refuses while a detour is open.
