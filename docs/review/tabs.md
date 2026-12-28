# The stage tabs

What the Concept, Model, Texture, Animation and Variants tabs show. For the reviewer.

## The tabs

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
  ([how the game plays a clip](../mobs/animating/layers.md#how-the-game-plays-a-clip)):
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
  ([the variants step](../mobs/workflow/variants.md)). Two dropdowns in
  the header, **Form** (main, female, old, ...) and **Coat** (main coat,
  dark, winter, ...), change the shown model at once, keeping the camera,
  the animation and its time; a form or coat not built yet is greyed out.
  While a form or coat is shown, the main model follows it in a small
  view in the corner (same camera, animation and time); **Swap** shows
  the main model large and the other small, **Hide** hides it. It is
  hidden while the main model is shown beside. A click in it writes no
  note. A note on a form or coat names it, on the page and in `notes`.
