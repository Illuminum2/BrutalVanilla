# The model viewer

Camera, parts list and selection. For the reviewer.

## The model view

The model fills the window beside the notes; the page reloads it whenever
the agent rebuilds it and keeps your camera. Drag to turn, scroll to
zoom, and use the buttons on the viewer for the named views, **Texel
grid** and **Flat grey**. The gizmo in the corner names the mob's front,
its own left and up, and the ground plate has a block grid (16 texels;
texels too when close) and an arrow where the mob faces. The plate and
its arrow are where they are: behind the model from above, over it
(see-through) from below, and the arrow's label hides where the model
covers it. **Rotation** draws three rings, pitch, yaw and roll, each with
an arrowhead in its positive direction, at the pivot of the part your
note's point is on (the model's centre without one); the button's tooltip
says the directions in words. Use them to say which way a part should turn
("head pitch -10"; [turns](../vocabulary.md#turns-pitch-yaw-roll)). **Beside it**
shows a second model (a form or coat) at the same camera, animation and
time, each named over its view, at the main model's scale (a calf beside the adult is drawn smaller;
each model stays centred in its own view, so their ground plates need not
line up), and with hidden parts hidden in both. The part list folds away
while a model is beside, so as not to cover it; a note on the model beside
keeps the zoom it is drawn at. A reference thumbnail opens the
reference as a window beside the model. Pins mark the points of open notes.

## Parts

**Parts**, on the right of the viewer, lists the model's parts as a
tree with the boxes under them. A row's checkbox adds that part, with
everything under it, to the selection or takes it out (a dash means part
of it is selected); a click on a name selects only that part (again to
unselect). The eye on the right of a row shows or hides the part with
everything under it, whatever the parts above it are: after **Hide all**
the eye of one part shows that part alone, after **Show all** it hides
one. The two buttons set every part once and switch nothing on for
later. An eye is faint when some of what is under it is hidden; a click
on it then hides all of it. Under the header, **Selection: Hide**,
**Show** and **Only** hide the selected parts and boxes, show them
again, or show them and hide everything else (a box with only some of
its voxels selected is hidden or shown whole). A hidden part cannot be
clicked on the model, but it stays in the list: select it there (its
name or checkbox) and press **Show**, or use its eye. Hidden parts are
not drawn; a reload shows everything again.

## Selecting

With the **Select** tool a click takes the smallest thing
under it, one voxel of a box (one texel of a flat plane); clicking the
same spot again takes its box, then its part, then the parts above it,
and after the top the voxel again. **Shift+click** adds to the selection,
and on something already selected takes it out: a selected part then
stays selected as its other parts and boxes, and a box as its other
voxels (outlined in grey). A click on empty space clears the selection.
The selection goes with every note on the model you save while it lasts
(the note box says so, and the note shows "selected: ..."), so a general
note can say "these three: thinner" without pointing; the sketch tools
act only inside it.

## How the page draws the model

The browser draws the model itself (WebGL), sharp at any size, from what
the server computes: each cube's faces and its place, and per frame of an
animation (60 a second) where every cube is, with the same sampler as
`preview`; what **Over** and **Ambients** add is added by the server
too, from the mob's play data. Its camera is `preview --camera`'s: the same yaw, pitch, zoom
and framing for the same size, so the view kept with a note is the one
the agent renders. A click is looked up by the server's renderer, which
also draws the before and after pictures. Where two boxes have faces in
one plane that overlap, the game shows them flickering where they are painted differently;
`check` reports that, and the page draws them steadily, the box earlier in the model in
front, as the server's renderer does. Without WebGL the page shows the
server's image at full size instead.
