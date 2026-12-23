---
name: mob-texture
description: The texture stage of a mob in this repository - choose or make colour ramps, then paint the box-UV texture by rules in model space in mobs/<id>/texture.py (shading by orientation and height, darkening at joints, clumped 3D noise, the face placed from a template) and refine it with the contributor. Use when a mob's card says stage = "texture", or when changing a mob's texture.
---

# Mob texture

Paint the texture with a script, `mobs/<id>/texture.py`, that `build.py`
calls on the built model (`import texture`, then `texture.paint(model)`).
Paint the animal, not the rectangles: `sheet.shade(ramp, rule)` hands a
rule every texel's position, normal, cube, face, `hidden` and `joint`
distance and 3D noise, so one rule covers every box and both sides
([texturing](../../../docs/mobs/texturing.md) has the calls and examples).
Rules in code give the vanilla look reliably and the same result every
run; templates place the few texels that carry character. The look is set
by the [style guide](../../../style/style-guide.md#textures).

## 1. Ramps

Every colour comes from a ramp in `style/palettes/` that the card's
`palettes` lists. Reuse an existing ramp where one fits. A new ramp
(agree it with the contributor; [how](../../../style/palettes/README.md#adding-a-ramp)):

- start from the material's midtone, add one shadow and one highlight,
  then fill in, 4 to 8 shades with even steps;
- shift darker shades towards cool and lighter ones towards warm rather
  than only darkening;
- check it beside a vanilla ramp of a similar material.

Use 3 to 5 steps of one ramp on a surface and about 8 to 16 colours in
the whole texture; `check` warns above 7 on a face or 16 in all.

## 2. Base shading by orientation

Light comes from the top left, and tops and fronts read brighter than
bottoms and backs. Give each texel a base step of the ramp from its
normal (`p.ny`, `p.nz`), for example top +1, front 0, sides −1, bottom
and back −2 around the midtone, and lighten the top edge rows by one step
(`p.fy`). Shade by height (`p.y`), not per box, so neighbouring boxes line
up: darker towards the belly and the paws.

## 3. Where boxes meet

Darken one step where a box meets another and on undersides: under the
body above the legs, the top of a leg where it enters the body, the neck
under the head (`- (p.joint < 1)`). This is the occlusion vanilla paints
in, and it makes the boxes read as one body. Check `sheet.hidden()`:
texels inside another cube never show, so paint nothing that matters
there.

## 4. Variation: never flat

Wrap the coat's rule in `break_up` from the start
(`sheet.shade(FUR, break_up(coat))`,
[texturing](../../../docs/mobs/texturing.md#never-flat-break_up)): the
neighbouring steps mixed in by clumped noise, borders between steps
dithered, a few single texels or tiny clusters a step off. No large
patterns unless the animal has them; markings at a larger noise scale.
Smooth skin, beaks and shells take a smaller `shift` and `speckle`; an
area that is truly uniform (a claw) says why in a comment. Keep the
rule's values inside the ramp: values beyond it clamp, flat. Never put
the darkest shade next to the lightest.

Sides: coat variation, speckle and ragged plane edges differ between
the flanks by default; give `mirror=True` only for eyes and markings
that are symmetric on the animal. Ragged or gappy edges on planes are transparent texels:
`sheet.clear(cubes=..., where=...)`. End `texture.py` with
`sheet.match_flush()`, so faces of two boxes in one plane (a leg's top
row on the body's side) carry the same colours and cannot flicker.

Check the flatness in numbers before showing it: `python tools/assets.py
ascii <id> --stats` prints each face's largest one-colour square and its
colours, and `check` warns at a 6×6 square.

## 5. The face and markings

Place the eyes, nose, mouth and markings from templates, small grids in
the `ascii` notation (`sheet.feature("skull", "north", EYE, ramps,
at=(1, 2), mirror=True)`), from the face grid written in the model stage.
Print the face as text to check it (`python tools/assets.py ascii <id>
--cube skull --face north`) rather than judging a picture, and print
`sheet.warnings`: a feature on a hidden texel is misplaced. Where the mob
blinks, add a second texture `<id>_blink` that differs only in the eye
texels.

## 6. Check, then show

```sh
python tools/assets.py build <id>
python tools/assets.py preview <id>
python tools/assets.py check <id>     # every colour from the card's ramps; no flat-texture warning
```

`check` names any texel outside the ramps by cube, face and position. Look
at the turnaround once for how it reads at a distance; for a close look at
one face use `preview <id> --view front --part <cube>` or `uvmap`. Then
follow the review loop
([workflow](../../../docs/mobs/workflow/review-loop.md#3-show-it-ask-change-answer)): a
critique list per round, each item confirmed changed (read back with
`ascii_face` or `Sheet.shades`), each note answered with what changed
("eye 1 texel lower, at y 3; brow shade 2 -> 1"). Read notes such as
"flat", "softer" or "dirty" with the
[vocabulary](../../../docs/vocabulary.md). After about three rounds
on one point without converging, ask the contributor plainly: a
question on the page with options.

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
contributor (two texture treatments); not for small things, at most about once per stage.
A second round on the same question names its options anew
(`--letters N M`), so the answer cannot be mistaken for the first round's.

When a change comes back from the model stage, keep the texture's rules
as they are: rebuild with `build <id> --compare`, which says per cube how
much of the texture stayed, and look only at the cubes it lists. A note on an earlier stage's tab, or a reopened stage, is handled at
that stage and the later ones rebuilt, without approving everything again
([back to an earlier stage](../../../docs/mobs/workflow/going-back.md#back-to-an-earlier-stage)).

## Done when

- every texel is painted by `texture.py` from the card's ramps, and reruns
  give the same image;
- faces are shaded by orientation, joints and undersides darkened, no
  flat areas (`break_up`), the face placed from templates with no
  warnings, the blink texture present where the mob blinks;
- `check` is clean, without warnings or with each one explained in
  `texture.py`, and the previews are fresh;
- every note is answered and the contributor signed off; the stage is
  pushed, `stage = "animated"` is set and the mob's issue says
  `status: animated`.
