# Notes

How to ask for a change, and what to do with the answer. For the reviewer.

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
