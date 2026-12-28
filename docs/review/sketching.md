# Sketching on the model

The tools that draw a wish on the model. For the reviewer.

## Sketching

The tools on the left of the viewer draw on the model what
words say badly. A sketch never changes the model: it goes to the agent
with your note, as exact numbers, and the agent carries it out in its
scripts.

| Tool | Tab | Does |
|---|---|---|
| **Note** | all | As always: a click writes a note. The default |
| **Select** | all | Selects voxels, boxes and parts ([selecting](viewer.md#selecting)); the other tools then act inside the selection only |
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
