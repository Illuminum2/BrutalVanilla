---
name: mob-model
description: The model stage of a mob in this repository - plan a part list and proportion sheet from vanilla mobs, build the model in mobs/<id>/build.py with the builder library, measure it, and refine it with the contributor on the review page. Use when a mob's card says stage = "model", or when changing a mob's geometry.
---

# Mob model

Build the model as code in `mobs/<id>/build.py` with the library in
[building](../../../docs/mobs/building.md); never write the `.bbmodel` JSON
yourself. Agents judge proportions and sides badly from pictures and well
from numbers, so this stage plans in numbers, checks in numbers, and uses
images only for what numbers cannot say. The loop with the contributor is
in [the workflow](../../../docs/mobs/workflow/review-loop.md#3-show-it-ask-change-answer);
the image budget in [AGENTS.md](../../../mobs/AGENTS.md#looking-at-images).

## 1. Part list and proportion sheet, before any box

Write both at the top of `build.py` as a comment or constants:

- **The part list:** every group with its boxes and sizes in texels, from
  the moving parts in `behaviour.md` and the rig's required names. Legs are
  one box each, as vanilla's. The body may be two or three boxes shaped to
  the animal (the ibex: a deep chest and a lower rump), never many small
  ones.
- **The proportion sheet:** head, body and leg as ratios of the body
  length, taken from the nearest vanilla mob and adjusted for the animal.
  Vanilla references: cow 10 boxes, head 8×8×6 on a 12×18×10 body, legs
  4×12×4; pig head 8×8×8, body 10×16×8, legs 4×6×4; fox 10 boxes, head
  8×6×6, body 6×11×6, legs 2×6×2; polar bear 10 boxes, head 7×7×7 with a
  5×3×3 mouth, two body boxes, legs 4×10×8 and 4×10×6. Vanilla heads are
  large against the body; keep that.
- **The size:** the card's size in blocks times 16 gives the overall
  texels to aim for. Check it first against the real animal and against
  the real and model sizes of the closest mobs we have, measured without
  tail, ears, horns and antlers
  ([size](../../../style/style-guide.md#models)); if the card's size
  breaks that rule, say so on the page before building.

- **The closest mobs we have:** the one to three mobs in `mobs/` most like
  this animal in build and size (a lynx: the fox and the badger; a moose:
  the red deer and the bison). Read their part lists, run `measure` on
  them and note their box count, leg thickness and head to body ratio
  next to the sheet. Stay as blocky as they are
  ([blocky, not 3D pixel art](../../../style/style-guide.md#models)).

Aim for about 6 to 12 boxes for a common mob, fewer for a small critter.
Shape comes from a few well-sized boxes, detail from the texture: no
stair-stepped layers of small boxes to round a back, belly, cheek or
haunch, and spots, toes, claws, ruffs and stockings are painted, not built.
Where a part needs a slope or curve (a sloping back, a neck, a folded
wing), set a whole box at an angle, as the golden eagle does, instead of
stepping small boxes.

## 2. Signature features and the face

Name the two or three features that make the animal read at a distance
(a bear: muzzle, round ears, shoulder hump, heavy forelegs) and spend boxes
there and nowhere else. Draw the face as an ASCII grid of the front of the
head, one character per texel, before modelling it: where the eyes sit,
how far apart, the snout's width. State those positions in texels in the
script.

## 3. Blockout, then details

Build the main boxes first: body, head, legs, tail, placed relative to one
another with `attach` and `mirror`, pivots at the real joints. Then:

```sh
python tools/assets.py build <id>
python tools/assets.py preview <id>
python tools/assets.py check <id>
python tools/assets.py measure <id>
```

Compare `measure`'s overall size, head/body ratios and leg lengths with the
sheet; fix the numbers, not the look. Faces of two cubes in one plane
looking the same way (a leg flush with the body's side and sunk into it)
flicker in the game unless painted alike; the texture stage handles it.
Once the pivots are set, run
`python tools/assets.py joints <id> --sweep`: a part that floats, or a
gap or large exposed area at small angles, means a pivot or overlap to
fix before anything is animated ([checking](../../../docs/mobs/checking.md)).
Where `behaviour.md` has a part reach far (a head that goes down to graze
or drink, a neck that strikes), plan the joint for it now: enough overlap,
and room in the neighbour for a hidden filler block that closes the gap
when the part moves away
([clips and gaps](../../../docs/mobs/animating/clips-and-gaps.md)); the
animation stage adds it when `joints` shows the gap.
`preview <id> --distance` is the cheapest image: open it to see whether
the silhouette and head read at 16 and 32 blocks. The review page, running
since the concept stage, switches to the model by itself. Look at the
turnaround once for the silhouette and against the vanilla neighbour.

Then add details where they earn their place: flat planes for thin parts
(ears, an overhanging fur tuft, fins), each in a
small part of its own whose pivot is the edge it hangs from
([flat parts](../../../docs/mobs/building.md#flat-parts-at-an-angle)). Rotate a
part at rest only where the anatomy rests at an angle. Antlers and horns
are real 3D boxes, thin branching tines, never planes. Before the
contributor sees the model, compare its box count and leg thickness with
the closest mobs from step 1; more boxes than they have is a reason to
simplify, not to add.

## 4. Forms and coats

Not in this stage: forms and coats are made after the animation stage is
approved, all in one step
([variants step](../../../docs/mobs/workflow/variants.md),
`mob-animation`). Model only the main mob now, but build it so a form
can change it: measures as names (an antler's length, a horn's curve)
rather than numbers spread through the script, and parts a form leaves
out (antlers) in parts of their own.

## 5. Notes from the contributor

Hand the stage over on the page: `python tools/assets.py notes <id>
--ask "..."` in the language selected on the page (the `REVIEWER'S LANGUAGE:` line) (what is ready, what to look
at). Ask on the page too, never in the conversation: every question is a
`notes <id> --question "..." --header "..." [--option "..." ...]`, or up
to four at once with `--questions-file`
([questions](../../../docs/review/answering-questions.md#questions)). Then run `notes <id>
--wait` right away and keep doing so: act on each note or set of answers
it hands you, resolve it, and wait again, until the approval comes; then
go straight on to the next stage. If you find a problem with the stage
after its approval and before you set the next one, take the approval
back with `notes <id> --withdraw "<why>"`
([taking an approval back](../../../docs/mobs/workflow/going-back.md#taking-an-approval-back)).
Run the wait in the foreground, and
only when nothing is left to do: only while it blocks does the page show
you waiting and let the contributor approve; at every other moment it
shows you working. Never run it in the background or as a quick check
(`notes <id>` reads the notes). A wait that prints `NOTHING YET` is run
again at once, however long the contributor takes. Your turn ends only
in `notes <id> --wait`, never in the conversation: never end it to ask,
to report or to say the stage is ready; whenever you are about to stop,
run the wait instead
([your turn ends only in `notes --wait`](../../../mobs/AGENTS.md#your-turn-ends-only-in-notes---wait)). A note's `attached image:` lines are
pictures from the contributor: open those the note needs, one at a time
([looking at images](../../../mobs/AGENTS.md#looking-at-images)).

Offer two options side by side (`notes <id> --options A B --ask "..."`,
[review](../../../docs/review/answering-questions.md#two-options)) only when there are two
genuinely different routes and the choice is a matter of taste for the
contributor (a silhouette decision); not for small things, at most about once per stage.
A second round on the same question names its options anew
(`--letters N M`), so the answer cannot be mistaken for the first round's.

For each round of notes:

1. Read every note (`notes <id>`), and write a critique list: one line per
   item, what will change and to which number.
2. Change the script, build, check, measure.
3. Confirm each item on the list by measurement that it changed as
   intended, then answer each note with the numbers
   (`--resolve <n> --reply "ear 3x3 -> 2x3; ear gap 2 -> 4 texels"`).

Read notes such as "chunky", "cuter" or "more fluffy" with the
[vocabulary](../../../docs/vocabulary.md). A note on an earlier stage's tab, or a reopened stage, is handled at
that stage and the later ones rebuilt, without approving everything again
([back to an earlier stage](../../../docs/mobs/workflow/going-back.md#back-to-an-earlier-stage)).

A vision model's "looks good" is not a check on proportions or placement;
quote `measure`. Placement notes often take several rounds; after about
three rounds on the same point without converging, stop and ask the
contributor plainly on the page: a question with two or three options,
the numbers you tried in its text.

## Blockbench

Blockbench is optional, for looking and for edits by hand. If the model is
edited by hand there, it no longer matches `build.py`: set
`source = "blockbench"` in the card and keep the `.bbmodel` as the source.
If you use the Blockbench MCP, its advice aims at a much more detailed
style; the style guide wins.

## Done when

- `build.py` starts with the part list and proportion sheet, and the face
  grid; the model matches them within a texel, per `measure`;
- the rig's parts are present under its names, pivots at the joints, and
  every part `behaviour.md` says moves is its own group;
- `check` is clean and the turnaround is fresh;
- every note is answered with numbers and the contributor signed off the
  stage; the stage is pushed, `stage = "texture"` is set and the mob's
  issue says `status: texture`.
