# The review page

The browser half of `python tools/assets.py review <id>`: the page a
contributor reviews a mob on ([review](../../docs/review.md)). Native ES
modules, no bundler and no build step: the browser loads the files as
they are.

## Folders

```
index.html          the mob's page: its markup, the stylesheets and the entry (mob/main.js)
item/index.html     the item's page, served at / for an item: the same markup with the item's own panes
core/               what any review pipeline shares
  state.js          the shared state, and `pipeline`: what the entry hands the core
  i18n.js           the core's texts (English, German), t/tr, the language switch
  helpers.js        $, el, the API with the busy indicator, ask, the marker, hover tips, panZoom
  page.js           start(): lays the page out (dividers, tiles), builds the rest, redraws texts
  viewer.js         the WebGL viewer and the image fallback
  tiles.js          the windows beside the model as tiles with dividers
  models.js         the viewers (also a choice's options), scenes and frames, drawing, overlays, turning and zooming
  animation.js      playback, the time bar, what the play data adds (hold, over, ambients)
  notebox.js        the note box and the points a note is on
  attach.js         images attached to a note or to answers
  notes.js          the notes list and the dialog of closed notes
  compare.js        a note's before and after
  agent.js          the agent's state and messages, the status card
  choice.js         a choice of two options: their live views in a dialog, the answer
  questions.js      the agent's questions
  pictures.js       the texture sheet, the reference images and the lightbox, marks on them
  markdown.js       inline Markdown and a small Markdown reader whose headings take notes
  parts.js          the part tree and the selection
  editor.js         the sketch tools
  signoff.js        the sign-off bar: Approve, Ship, Reopen
  review.css        the page's look, with a pipeline's concept page, the approval bar and the stage tabs
  editor.css        the sketch tools and the part tree
mob/                the mob pipeline
  main.js           the entry: hands the core what is the mob's own, loads the mob, watches it
  texts.js          the mob's texts
  stages.js         the stages as tabs: reached, showing one, restoring what a note was written on
  variants.js       the main model, forms and coats, the model beside it, the inset
  concept.js        the concept tab
  mob.css           the look of the mob's parts
item/               the item pipeline
  main.js           the entry: hands the core what is the item's own, loads the item, watches it
  texts.js          the item's texts
  stages.js         the stages as tabs (concept, icon, held), restoring what a note was written on
  members.js        the members of the item's family: the chosen one, the one beside it
  icon.js           the icon tab: the sprite large, the captioned slots in the grid by two axes or a set
                    across folders, the vanilla neighbours, notes on texels
  concept.js        the concept tab
  item.css          the look of the item's parts
block/              the block pipeline (its page is block/index.html)
  main.js           the entry: hands the core what is the block's own, loads the block, watches it
  texts.js          the block's texts
  stages.js         the stages as tabs (concept, texture, placed), restoring what a note was written on
  faces.js          the texture tab: the block turned on a 2D canvas (no WebGL needed) or its textures flat as a
                    sheet, one sketch on both with the flat painter (core/flatpaint.js), notes on texels
  views.js          the built views (a wall, a floor, beside vanilla blocks ...) on the placed tab
  concept.js        the concept tab
  block.css         the look of the block's parts
```

The modules import each other by name. A module's own setup at load
time touches only modules below it (state, i18n, helpers, viewer, tiles,
attach); what needs the whole page is set up in `start()` (page.js), in
a fixed order. Calls between the core's modules go both ways at run
time; those are import cycles the browser resolves, as nothing runs
during loading that needs the other side.

## Core and pipeline

The core knows the page's parts but not what is reviewed. The entry of
a pipeline calls `start()` once with what is its own (`pipeline` in
core/state.js lists every field and its default):

- `texts`: its text tables, `{en: {...}, de: {...}}`, added to the core's;
- `tabs`: its tabs and what each shows: `model` (the model viewer),
  `flat` (always flat grey), `texture` (the texture sheet and the paint
  tool), `play` (playback), `captions` (each viewer names its model);
- `clipKinds`: the kinds of clip in the animation dropdown, in order;
- hooks the core calls: `loadInfo`, `renderTabs`, `renderSign`,
  `restore(note)`, `relabel`, `noteStage(pending)`, `modelLabel(file)`,
  `noteTags(note)`, `describeTarget(target)`;
- `extraSlots`: views drawn after the viewers at the first one's camera
  (the mob's inset), pushed by the pipeline's module that makes them.

A pipeline adds its own fields to `state` in the module that uses them
and sets the first tab (`state.tab`). The page's markup is the
pipeline's (index.html is the mob's) and keeps the ids the core looks
up.

## A new pipeline

A further pipeline gets a folder beside `mob/` and `item/` with its
own entry, texts, tabs and hooks, and its own page that loads
`/core/*.css` and its entry as `<script type="module">`. It imports
what it uses from `../core/`, never from another pipeline. The core's
modules look up their elements when they load, so the page keeps the
core's markup (the viewer, the note box, the dialogs) even for what it
does not show: `item/index.html` is the mob's page with other panes.
What a pipeline needs that only another has moves into the core, as
the sign-off bar did.

## Serving

The server (`tools/brutalvanilla/review.py`) serves any `.html`, `.js`
or `.css` file under this folder by its path, `/` as index.html (for
an item as item/index.html), with
its content type; a path that leaves the folder (`..`, an absolute path,
a link out of it) is refused. A new file needs no change to the server.

## Debugging

In the browser's console, `review` holds the page's state and a few
functions: `review.state`, `review.note(13)`,
`review.openCompare(review.note(13))`, `review.restore(note)`,
`review.showTab("texture")`, `review.loadNotes()`.

## The objects page

`objects/` is a page of its own for the procedural objects of the
library in `game/` (trees, boulders): a grid of objects generated from
fresh seeds, Regenerate for a new batch, a click to replay one object
from its retained inputs (definition, seed, age, environment) and see
whether the replay equals its grid entry, its seed, age and revision,
and a blocks panel with one cube per material role, its name and colour
beside it. The age slider runs from 0 to 1 with the named ages (shoot,
young, mature, old) under it; once it rests it asks for the same seeds
at the new age (`/api/batch` with `seeds` in place of `count`), so the
same trees grow, and `?age=0.25` opens the page at an age. Each object
stands on a plate at y = 0 with a line per block and an arrow to the
north, and a corner gizmo shows north, east and up. Blocks are coloured
by role (`objects/roles.js`, which has room for a texture path per role).
Without WebGL 2 the grid says so in place of the objects.
It shares no module with the core: its own entry (`main.js`), texts
(`texts.js`, English and German, the same remembered language) and
WebGL view (`view.js`, one canvas behind a grid of cells).

The server is `tools/objects_review.py`. It keeps the library's Java
process running through `tools/objects_bridge.py`: one JSON request per
stdin line, one response line per request on stdout, diagnostics on
stderr. It numbers the requests, waits `--timeout` seconds for an
answer, restarts the process after a crash or a hang and sends the
batch once more, and stops it on exit. Each request carries the chosen
definition inline, read from its file at that moment, so an edited
definition shows on the next Regenerate without a restart. Seeds are
64-bit decimal strings end to end.

Without Java, the stand-in the tests use draws a stick-and-cone tree
and a lump boulder:

```sh
.venv/bin/python tools/objects_review.py \
  --java-cmd ".venv/bin/python tests/fixture/objects/fake_library.py" \
  --definitions tests/fixture/objects/definitions
```

and open <http://127.0.0.1:8790/>. With the library built, point the
command at its jar and the definitions at its folder (or set
`AOA_OBJECTS_JAVA` and `AOA_OBJECTS_DEFINITIONS`):

```sh
.venv/bin/python tools/objects_review.py \
  --java-cmd "java -jar <path to the library jar>" \
  --definitions <folder of definition JSON> --log /tmp/objects-java.log
```

`--port` changes the port, `--log` keeps the process's stderr. In the
browser's console, `objectsReview.state` holds the batch and the replay.
The tests: `python -m unittest discover -s tests -p test_objects_review.py`.

Without a browser, `tools/objects_collage.py <id>` writes one PNG of a
definition: ages across, seeds down, at one scale with a player and a
ruler, through the same bridge (it uses the built review jar and the
bundled definitions; see its `--help`).
