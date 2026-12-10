# Review

Two kinds of review shape a mob. While it is made, the contributor looks
at it on the local review page and leaves notes for the agent, stage by
stage ([workflow](mobs/workflow.md#3-show-it-ask-change-answer)). In the pull
request, the project owner approves the look; a maintainer may check the
rest first. This page describes the review page and what each stage is
judged on.

## The review page

**Reviewer.** The agent runs `python tools/assets.py review <id>` as soon as
the mob is claimed and gives you the address it prints
(`http://127.0.0.1:...`; only this computer can open it). The header shows
the stages as tabs, **Concept | Model | Texture | Animation**, and an
EN/DE switch. The card's current stage has a dot; stages not reached yet
are greyed out. Each tab shows its own view of the current model, so you
can always go back and look:

- **Concept** is one screen: the name, real animal, habitat, size and
  tier; the summary lines of `behaviour.md`; the animations, forms and
  coats from the card; the reference images as thumbnails (click one to
  enlarge it). `behaviour.md` and `idea.md` in full are under
  **Details**.
- **Model** shows the geometry in flat grey at rest, each box with a thin
  darker outline so boxes of the same grey still read.
- **Texture** shows the textured model; **Texture sheet** opens the
  texture beside it (on the Animation and Variants tabs too), enlarged with whole pixels, with the faces'
  rectangles (**UV layout**) over it. The sheet shows the selection
  (selected boxes' faces tinted, selected cells' texels filled) and the
  painted texels of the sketch, and the **Note**, **Select**, **Paint**
  and **Erase** tools work on it as on the model: a click on a texel
  writes a note there (on the faces that texel lies on; **Shift+click**
  adds more points), selects the cell of the box
  under it, paints it or takes the paint back.
- **Animation** shows the textured model with the row above it that picks an
  animation to play or scrub. The dropdown lists the clips by their
  kind, as the game plays them
  ([how the game plays a clip](mobs/animating.md#how-the-game-plays-a-clip)):
  gaits, actions, ambients and gestures, an action with its loop
  section ("graze · 6 s · loop 1.6–4 s"). A clip plays alone at first,
  as it is keyed; three controls add what the game adds, each shown
  only where the chosen clip has it:
  - **Hold**, for an action with a loop section: playing goes in once,
    then round the section for as long as Hold is on, and out when it
    is released. The section is the coloured band on the time bar, and
    the time label flashes each time playing jumps from the section's
    end back to its start: that jump is the seam to judge. Scrubbing
    covers the whole clip either way.
  - **Over** puts a clip under the chosen one: for an action a gait of
    its `with`; for a gesture or an ambient a gait, or an action held
    in its loop section, that leaves its anchor free (a whistle over the
    lookout).
  - **Ambients** adds the mob's ambients, as while it stands. With
    nothing under **Over** this is the clip over standing.

  The line after the controls names what is added and what a claim
  silences ("with walk · quiet: breathe, sway"): a gait is quiet on the
  parts an action claims, an ambient or a gesture on every claimed part,
  and as a whole when its anchor is claimed. A gesture's own claims
  silence nothing here. The added clips run on while the chosen clip
  repeats, each going round its own length (a held action round its
  loop section), so their phase against it changes from one pass to the
  next as it does in the game. The page shows no blend between states,
  no `every` timing, no hurry and no looking that the game drives.
- **Variants**, only when the card has `[forms]` or `[coats]` (or the
  old `[variants]`), opens after the animation stage is approved
  ([the variants step](mobs/workflow.md#the-variants-step)). Two dropdowns in
  the header, **Form** (main, female, old, ...) and **Coat** (main coat,
  dark, winter, ...), change the shown model at once, keeping the camera,
  the animation and its time; a form or coat not built yet is greyed out.
  While a form or coat is shown, the main model follows it in a small
  view in the corner (same camera, animation and time); **Swap** shows
  the main model large and the other small, **Hide** hides it. It is
  hidden while the main model is shown beside. A click in it writes no
  note. A note on a form or coat names it, on the page and in `notes`.

**Windows beside the model.** The texture sheet and each reference
opened from a thumbnail are windows, tiled around the model like a
tiling window manager. The model view (with a model beside it and the
animation row), the notes on the right and the bar at the bottom stay
where they are. Each tile has a row of tabs, one per window, with an
icon (a chessboard for the texture sheet, a picture for a reference)
and the name, shortened; hovering a tab shows the whole name and an
**×** that closes it. Under the tabs the window has its own controls:
the caption, **UV layout**, **Enlarge**, **Reset view**.

- **Drag a tab** to an edge of the model view or of a tile to split
  there: left, right, above or below. Drag it onto another tile's tabs
  or its middle to make it a tab there, or along its own row to reorder.
  While dragging, the place it would take is shown.
- **The bars** between tiles, between the model and a model beside it,
  and before the notes drag their sizes, down to a minimum.
- A closed window keeps its place: the texture sheet (closed on the
  Model tab) comes back where it was; a tile with no open window folds
  away and the others take its space.
- The layout, the notes' width and the work area's height are kept in
  this browser; the button at the right of every row of tabs (**Reset
  layout**) puts all open windows in one tile right of the model.
- In a narrow window everything is stacked, tiles below the model, and
  tabs only switch and close; the bar under the work area sets its
  height.

The texture sheet and the references, in a tile or enlarged, zoom and
pan: scrolling (or a pinch) zooms at the pointer, and dragging pans.
**Reset view** puts the image back.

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
("head pitch -10"; [turns](vocabulary.md#turns-pitch-yaw-roll)). **Beside it**
shows a second model (a form or coat) at the same camera, animation and
time, each named over its view, at the main model's scale (a calf beside the adult is drawn smaller;
each model stays centred in its own view, so their ground plates need not
line up), and with hidden parts hidden in both. The part list folds away
while a model is beside, so as not to cover it; a note on the model beside
keeps the zoom it is drawn at. A reference thumbnail opens the
reference as a window beside the model. Pins mark the points of open notes.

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

**Selecting.** With the **Select** tool a click takes the smallest thing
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

**Sketching.** The tools on the left of the viewer draw on the model what
words say badly. A sketch never changes the model: it goes to the agent
with your note, as exact numbers, and the agent carries it out in its
scripts.

| Tool | Tab | Does |
|---|---|---|
| **Note** | all | As always: a click writes a note. The default |
| **Select** | all | Selects voxels, boxes and parts (above); the other tools then act inside the selection only |
| **Add voxel** | Model and later | A click on a face adds one solid texel of geometry out of that face, in the part's own direction; a click on a sketched voxel stacks the next on it. Means: exactly this |
| **Sketch block** | Model and later | The same, drawn as an outline. Means: something about here, roughly this shape |
| **Paint texel** | Texture and later | Colours the clicked texel, of the model or of a face of a solid sketched voxel: with a colour of the mob's ramps (with **Vary shade**, on by default, each texel takes that step or a neighbour's, so an area is not flat) or with a **Custom colour**, which is marked "not in the palette" |
| **Erase** | all | Removes the painted texel, sketched voxel or sketch block under the click; on a painted voxel the paint goes first |

Each tool says its name and what it does as soon as the pointer rests on
it.

Beside the toolbar a box each shows the **Selection**, the **Model
changes** (voxels and sketch blocks) and the **Texture changes** (painted
texels, with the colours while painting). Each box has its own undo and
clear; Ctrl+Z (⌘Z) undoes the latest model or texture change. When the
viewer is narrow, the buttons over it wrap onto more rows and the
toolbar, its boxes and **Parts** move down below them. A model shown
beside the main one follows its camera and settings and shows the
selection only where its parts have the same names (and the selected
cells exist); a sketch is drawn on its own model only.

While a sketch exists, the note box says what it holds ("2 voxels, 3
sketch blocks, 4 texels") and **Save note** sends it with the note, a general
note too; the sketch is then cleared. Opening the note shows its sketch
on the model again.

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

Notes are how you ask for changes:

- Click a point of the model, of the texture sheet (Note tool) or of a reference image, or
  **Note** on a concept block, type what should change and save.
  **General note** has no point. The box stays open, with your text,
  while you turn, zoom, switch views or tabs and while the model is
  rebuilt; clicking the model again moves the note to that point. It
  closes only with **Save note** or **Cancel**; drag it by its edge or
  its top line to move it out of the way. Click a note to see what it
  was written on again.
- **Shift+click** adds another point to the open note, for a note about
  several places at once (both ears, every leg, this spot of the photo
  and that texel): on the model, on the texture sheet and on any
  reference image, beside the model or enlarged, in any mix. Bring up
  another window's tab between the clicks as you like: only clicks into
  a picture count, tabs, bars and buttons change nothing. The box counts
  the points (**3 points**), each gets a mark that keeps its size at
  every zoom, and the saved note a pin per point on the model. The
  points on the model go in one view: to add one after turning the
  model, turn back to the note's view first. A plain click starts again
  with one point.
- **Attach image** in the note box adds pictures to the note (a sketch, a
  photo, a screenshot of a game); dragging image files onto the box or
  pasting one into the text does too. PNG, JPEG, GIF or WebP, up to
  10 MB each and 8 per note; the box shows them small, and **×** removes
  one before you save. The saved note shows them as thumbnails; click
  one to see it large. They are kept in `mobs/<id>/review/attachments/`
  and never committed, since they may be other people's work.
  **Shift+Enter** saves the note; Enter alone starts a new line.
- A note belongs to the stage of the tab it was written on: a note on
  the **Model** tab while the mob is in the texture stage asks for a
  model change. That is the light way back to an earlier stage.
- An answered note shows the agent's answer and, for a point of the
  model, your view before and after the change: click the note for both
  **side by side** at the same size (with **Earlier round** and **Later
  round**, or ← and →, when the note has several; **Show on the model**
  takes the viewer to the note's view). The view opens zoomed on the
  pixels that differ and says how many there are; scroll to zoom and
  drag to pan, and both pictures move together (**Zoom to the change**
  and **Whole picture** frame them again). **Swipe** lays the after
  picture over the before, cut at a line you drag; **Flip** shows one at
  a time in the same place, and Space or a click switches. **Mark
  changes** colours the pixels that differ over the faded picture. Then
  one of three:
  - **Accept** it.
  - **Add instructions**: say what is still wrong or what more you want.
    It goes to the same note, which is in work again and keeps its
    number; the note shows the whole exchange in order. Text is needed;
    images attach as for a note.
  - **Revert**: the agent undoes what it changed for its latest answer to
    this note, with your reason if you give one, rebuilds and answers
    again; what later notes changed stays. The note then closes as
    **Reverted**.
- **Accept all (n)** accepts every answered note at once, after a
  confirmation (**Cancel** is the default, so a slip does nothing). Notes
  in work and revert requests are not touched.
- Accepted and reverted notes leave the list; **Closed (n)** opens them
  in a window, where each can still get **Add instructions** (an accepted
  one also **Revert**). Only the agent answers a note.

At the top of the sidebar a card says what the agent does: **The agent
is working** (on which notes, or going on after your approval) or **The
agent is waiting for you**, and whether it asks you to choose. It says
waiting only while the agent listens for you (`notes --wait` runs and has
nothing to hand over); at every other moment, also when the agent has
stopped, it says working. The agent's messages are under it.

The bar at the bottom has **Approve <stage>** for the card's stage, or
**Ship** in the last stage (animation), which says you are happy with
the whole mob. With forms or coats, the animation stage is approved first;
**Ship** comes once they are built and covers them too. With notes still open it asks first. After the approval
the bar waits for the agent and the page goes to the next stage's tab by
itself.

The approval, **Ship**, **Reopen** and the confirm below show only while
the agent waits for you: while it works, what you see may still change.
The bar then says the agent is working, and the server refuses a sign-off
sent from a page that has not caught up. Notes can be written at any
time; they wait for the agent. Anything you send (a note, an answer, an
approval) ends its wait, so the buttons go until it waits again.

The agent may take your latest approval or Ship back when it finds a
problem with that stage before it has moved on, or must work on it again.
The status card then says so and why, and the approval comes back once
the stage is ready again. It can only take back your latest decision, and
only while it is still in that stage: once it has started the next stage
(or the forms and coats), or `ship` has committed the Ship, the approval stands,
and a change goes through **Reopen**.

**Reopen <stage>** on the tab of a finished stage (after Ship also **Back
to animation**) takes that stage back into work, with an optional note
on what should change. It is a detour, not a reset: your approvals and
Ship stand. The agent changes that stage and rebuilds what comes after,
and the page shows the result with the later stages applied. When it
looks right, one button, **Looks good, back to <stage>** (or **back to
shipped**), returns the mob to where it was. If the page is no longer
running (the agent stops it after Ship), ask the agent to continue the
mob: it starts the page again and you reopen there, or just tell it what
to change. Once the mob is merged, ask for an update: the page opens it
as it was just before **Ship**, every stage approved, and you write
notes or reopen a stage, then press **Ship** again
([updating a merged mob](mobs/workflow.md#updating-a-merged-mob)).

### Two options

Now and then the agent offers two options, when there are two
genuinely different routes and the choice is yours to make (a
silhouette, two texture treatments). They pop up in a window over the
page: both models, live, with the agent's question. Each is named by a
letter, **A** and **B**, or others the agent picks (a second round may
be **N** or **M**). Both turn and zoom together (drag, scroll, or the
standard views), the animation row above them plays both, and parts
hidden in the part tree are hidden in both. Three ways to look at them,
as with a note's before and after: **Side by side** (stacked in a narrow
window), **Swipe** (one over the other, cut at a line you drag) and
**Flip** (one at a time in the same place; Space or a click switches).
Answer with **Take** and the letter, or **Neither**; a note to go with
the answer is optional. **Minimise** (or Escape) closes the window
without answering, to look at the model: a button floating over the
page, or the status card, brings it back while the choice is open. The
answer reaches the agent like a note, and the window closes.

### Questions

The agent asks its questions here, never in the conversation. Its open
questions (one to four at once) pop up as a card over the page, on any
tab: for each a short header and the question, with radio buttons (take
one), checkboxes (take any) or a text box. A choice always has
**Other** with a text field besides the agent's options; an option the
agent recommends is marked. To look at the model first, **Minimise**
the card (or press Escape): it becomes a button floating over the page,
which brings it back with what you already chose; it stays until you
answer. **Send answers** (or Shift+Enter, anywhere in the card, once every question has an answer; Enter alone starts a new
line in a text field) sends them all together. **Attach image** under
the questions (or dropping or pasting images on the card) sends pictures
with the answers, as for a note. They reach the
agent like a note, which lists the questions and your answers; the agent
answers it as any note. If questions arrive while you write a note, they
wait as the floating button.

Reference images live in `mobs/<id>/refs/` with their source, licence
and a short note in `refs/sources.json` (`{"side.png": {"source": "...",
"licence": "...", "note": "..."}}`). These files are never committed.

### German

**The selected language.** The EN/DE switch is the reviewer's language,
and the tools tell the agent: every `notes` command and `review <id>`
starts with a line `REVIEWER'S LANGUAGE: German (de), selected on the
review page. ...`, a change is announced (`LANGUAGE CHANGED since your
last wait: ...`) and by itself ends a `--wait`, and each note, round and
approval says which language the page was in when it was sent. The agent
writes everything the reviewer reads in that language only, whatever
language the conversation or an older note is in.

The page's own texts are in English and German. The mob's texts are
English (everything committed is English); for a German-speaking
reviewer the agent writes `mobs/<id>/review/de.json` (never committed),
mapping the exact English text the page shows to German:

```json
{"Ambles, head low, stopping to sniff.": "Trottet mit gesenktem Kopf, bleibt zum Schnuppern stehen."}
```

Keys are a card value (name, real animal, habitat, an `[animations]`,
`[forms]` or `[coats]` line), a summary bullet without its `- `, a heading without
its `#`, a paragraph or list item of the full texts, an answer to a note,
a choice's question or label, or a question's header, text, option
label or option description. Without an entry the English shows.

Notes may be written in any language, whatever language the page shows.
For each note that is not in English the agent stores an English text
before it commits, with `python tools/assets.py notes <id> --english <n>
--text "..."`; the note keeps your words as `original` and the page keeps
showing them. For a written answer to a question (an **Other** text or a
text answer) the agent adds which answer it is: `notes <id> --english <n>
--answer <k> --text "..."`, where `<k>` is the question's number in the
note (1 to 4).

**Agent.** `python tools/assets.py notes <id>` prints the open notes with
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
([objections](../mobs/AGENTS.md#notes-and-objections)). `--render` does not
draw the sketch.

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

For a note on a point, `--resolve` renders the note's view again from the
current model and compares it with the view the reviewer saw. It records
how many pixels changed in the whole view and in the 64 x 64 pixel square
centred on the clicked point, and refuses when nothing in that square
changed. For a note on several points it records a square per point and
refuses only when none of them changed; check the others yourself in
the numbers it prints. A note answered without a visible change at its point (a walk
speed, a remark about something elsewhere) takes `--force`; the answer is
then marked as not verified. A change is not proof the note is answered
well: a change elsewhere that moves the framing changes the square too.
The reviewer judges the before and after. Other notes resolve with the
answer alone.

**Further instructions and reverts.** A note is a thread of rounds:
the note, your answer, then perhaps further instructions and your next
answer, in the same note. `notes` prints it oldest first and marks the
one to act on:

- `round K, further instructions` with `>>> the current instruction, not
  answered yet`: read the whole thread, since it says what was tried, and
  carry out the latest instruction. Change, build, measure, then
  `--resolve <n> --reply "..."` as for any note; for a note on a point
  the before picture is the previous round's after. A text not in English
  gets its English with `--english <n> --text "..."` (the latest round by
  default, `--round <k>` for another).
- `round K, REVERT REQUESTED: undo what you changed for round J`, with
  the reviewer's reason: undo that change in the scripts. `your change
  then: diff: mobs/<id>/review/changes/<hash>.diff` is what you changed
  in the mob's source files for that answer, recorded when you resolved
  it (never committed). Read it and take out this note's part by hand;
  do not apply it backwards blindly. "changed together with #4" means one
  build answered several notes and the diff holds them all, and whatever
  later notes changed on top stays. Without a diff (an older answer,
  another computer, a hand-made model) the reply of that round says what
  was changed. Build, check that the numbers are back where they were
  (`measure`), then `--resolve <n> --reply "..."` with them ("tail 8 ->
  10 texels, as before note 2"): the note closes as reverted. A revert
  request is an open note: `--wait` returns for it and `ship` refuses
  while one is open.

Resolve one note, or the notes of one build, and then wait again: the
recorded diffs are cut at each wait, so answering across several builds
without waiting blurs which change belongs to which note.

Only the reviewer deletes or accepts notes, adds instructions and asks
for a revert. `notes <id> --wait`
returns at once while a note is open (new, reopened or not answered
yet), and otherwise within a second of a new note, an approval, Ship, a
reopened stage or its confirm. It prints `ARRIVED:` with every open note,
what happened since the last wait, and where the mob stands. After 90
seconds (`--timeout <minutes>`; agent shells stop a command after two
minutes) it prints `NOTHING YET` and exits with code 3: run the same
command again at once. Only while it blocks with nothing to hand over
does the page say **The agent is waiting for you** and offer the
approval, Ship, Reopen and the confirm; otherwise it says **The agent is
working**, with what the last wait handed over. So run it in the
foreground and only when nothing is left to do, never in the background
or as a check while working (`notes <id>` reads the notes). `--wait`
touches `review/waiting` while it listens and writes
`review/handling.json`, both never committed. A wait that ran its full
time leaves `review/waiting` counting for 15 seconds, the time to run it
again; one stopped by the shell removes it, and one killed outright stops
counting after 3 seconds.

A note's attached images are printed as `attached image:
mobs/<id>/review/attachments/<file>` lines. Look at them as at any image
([looking at images](../mobs/AGENTS.md#looking-at-images)): the ones the note
needs, one at a time. They are never committed; a note written on
another computer names images that are not there.

A reopened stage ("reopened: stage 'texture' with note #7, a detour from
stage 'animated', shipped") keeps the card's `stage` and the approvals:
change that stage, rebuild the later ones, answer the notes and wait for
the reviewer's confirm ("confirmed: ... back to stage 'animated',
shipped"); [the workflow](mobs/workflow.md#back-to-an-earlier-stage) has the
steps. `ship` refuses while a detour is open.

`notes <id> --ask "..."` puts a message from the agent at the top of the
page's sidebar, under **From the agent**, newest first with its time, for
the stage the card is in: the hand-over of a stage ("the model is ready;
look at the hump from the side"), what you did and why, an objection's
reason. It is one way: it asks nothing. Write it in the contributor's
language; the messages are kept in `review/messages.json`, which is
never committed. The reviewer goes on with notes or the approval.

**Questions.** Everything you need the reviewer to answer is a question
on the page, never a question in the conversation or in a `--ask`
message. One question:

```sh
python tools/assets.py notes <id> --question "How long should the tail be?" --header "Tail" --option "Short" "a stub, as a bear's" --option "Long" --recommend 1
```

`--header` is a short label (up to 24 characters) shown over the
question. Each `--option` is a label and an optional one-line
description; give 2 to 4. `--recommend <n>` marks option `n` (1 for the
first); `--multiple` lets the reviewer take several (checkboxes instead
of radio buttons). Without `--option` the question takes a free text.
A choice always offers **Other** with a text field as well, so do not add
an "other" option yourself. With `--ask "..."` in the same command, the
hand-over message goes up with the questions.

Several questions at once (up to four) go in a JSON file, written with
your own file tool into your system's temporary folder (no JSON on the
command line, so the same works in PowerShell, cmd, bash and zsh), and
`notes <id> --questions-file <path>`:

```json
{"questions": [
  {"header": "Ears", "question": "Which ear shapes?", "kind": "multiple",
   "options": [{"label": "Round", "description": "like a brown bear's"},
               {"label": "Pointed", "recommended": true}, "Tufted"]},
  {"header": "Fur", "question": "How shaggy?", "options": ["Short", "Shaggy"]},
  {"header": "Sound", "question": "What should it sound like when it idles?"}
]}
```

`kind` is `single` (one option; the default with options), `multiple`
(any) or `text` (the default without options); an option is a label or
`{"label", "description", "recommended"}`. The file may be UTF-8 or the
UTF-16 Windows PowerShell writes by default. Questions, headers and
options are English, as everything committed (German in `de.json`). One
set of questions is open at a time, kept in `review/questions.json`
(never committed) until the reviewer answers; ask everything you have at
that moment in one set. The answers arrive with `notes <id> --wait` as a
note in `notes.json` that holds the questions and, per question, the
options taken and the written text (`ANSWER:` lines); carry them out and
resolve the note like any other. A note you asked about stays open
while you wait for the answers: `--wait` does not hand it over again
until the questions are answered, so run it right after asking, with
the note unanswered.

What to use when: `--ask` tells, a question asks, and `--options` asks
about two built models that are seen side by side (a question cannot
show a model). Ask a question as soon as you need an answer rather than
guessing, and keep it to what only the reviewer can decide: a taste, a
fact about the animal they know, which of two routes; the numbers you
can measure yourself.

`notes <id> --options A B [--labels "..." "..."] [--letters N M] --ask "..."`
offers two options: two `.bbmodel` files inside the mob's folder, given
from the repository root or the mob's folder, usually built into the
git-ignored `mobs/<id>/options/`. They are named A and B, or by
`--letters`: two different names of one to three letters or digits, so
that a later round reads "N or M" and is not confused with the earlier
A and B. The question and labels are English (German in `de.json`). One
choice is open at a time, kept in `review/choice.json` (never
committed) until the reviewer answers; the answer is a note in
`notes.json` with the question, both options by their letters and which
was taken, which you carry out and resolve. Offer two options only when the routes really
differ and the choice is a matter of taste (a silhouette decision, two
texture treatments), not for small things, and at most about once per
stage.

`python tools/assets.py review <id> --stop` stops the mob's running page
(it asks the server through 127.0.0.1, so it works the same on every
system; the port is in `review/server.json`, never committed).
`python tools/assets.py measure <id> [--animation <name>]` prints sizes,
ratios, rotations, foot heights and (for the walk) foot contacts to quote
instead of judging them from images; `--pose <name>` prints a pose's numbers.

The notes, answers, approvals and evidence numbers live in
`mobs/<id>/review/notes.json` and are committed with the mob. The before
and after pictures are in `mobs/<id>/review/shots/` and are not
committed; a note whose before picture is missing (written on another
computer) can only be answered with `--force`.

## In the pull request

The pull request touches one mob's folder (plus a new ramp in
`style/palettes/`, the backlog file the claim moved, and the agent's
[feedback](../feedback/README.md): its note `feedback/<id>.md` and any
problem files), and:

- `python tools/assets.py check <id>` is clean (the pull request's checks
  run it too);
- the preview images in `mobs/<id>/preview/` were made by
  `python tools/assets.py preview <id>` from the committed model;
- the [style checklist](../style/style-guide.md#checklist) holds;
- anything not the author's own work has its origin recorded
  ([CONTRIBUTING](../CONTRIBUTING.md#recording-origin)).

The draft pull request gets a push after every stage, so the owner may
look early and comment. The reviewer looks at the preview images first,
and may open the `.bbmodel` in Blockbench or run the review page on the
branch for a closer look.

## What each stage is judged on

**Concept**

- **Behaviour:** `behaviour.md` says what the mob does in plain words, and
  every animation in the card follows from it; the set matches the tier.
- **Gait:** the walk's gait is the real animal's, with its speeds.

**Model**

- **Silhouette:** the animal is recognisable from far away, from the side
  and from the front.
- **Proportions and size:** right next to the vanilla neighbours on the
  card, and matching the card's size.
- **Detail:** as few boxes as the mob needs, no more detailed than its
  neighbours; whole texels; rotations only where the anatomy rests at an
  angle.
- **Rig:** every part the [rig](../rigs/README.md) requires, under its
  names; pivots at the real joints, so the parts will turn naturally.

**Texture**

- **Palette:** every colour from the ramps on the card; a new ramp follows
  the [palette rule](../style/style-guide.md#textures).
- **Shading:** like vanilla: low noise, soft contrast, light from the top
  left, no outlines, no pure black.
- **From far away:** the markings and the face still read at a distance.
- **Blink:** `<id>_blink` differs only in the eye texels, where the mob
  blinks.

**Animated**

- **Motion:** against footage of the real animal, following the
  [believable motion](../style/style-guide.md#animation) rules: linked
  parts, passive parts late and smaller, nothing popping out of a surface.
- **Loops:** loops run without a jump at the seam.
- **The walk:** leg swing and stride fit the mob's speed; no sliding feet.

## Approval

Only the owner's approval of the pull request counts; an approval or
Ship on the review page does not. When the owner approves, the stages they
approved get their date under `[approved]` in `mob.toml` (set by the
owner, or by the agent on the owner's word in the pull request), for
example `model = 2026-12-01`, and the owner merges the pull request on
GitHub. A new mob's pull request is merged only by the owner, and only
after reviewing it: neither a contributor nor an agent merges, approves
or auto-merges it. Changes the owner asks for are made on the same
branch.

Changing an approved stage later (a new model under an approved texture,
say) needs a new review of that stage and every stage after it; the old
dates are removed in the same pull request.
